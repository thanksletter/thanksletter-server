package com.thanksletter.app.core.rollingpaper.presentation

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ROLLING_PAPER_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperRealtimeMessageResponse
import java.io.IOException
import org.springframework.stereotype.Component
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator
import org.springframework.web.socket.handler.SessionLimitExceededException
import org.springframework.web.socket.handler.TextWebSocketHandler

@Component
class RollingPaperRealtimeHandler(
    private val sessionRegistry: RollingPaperRealtimeSessionRegistry,
    private val objectMapper: ObjectMapper
) : TextWebSocketHandler() {

    companion object {
        private const val SEND_TIME_LIMIT_MILLIS = 1_000
        private const val SEND_BUFFER_SIZE_LIMIT = 65_536
    }

    override fun afterConnectionEstablished(session: WebSocketSession) {
        sessionRegistry.joinSession(
            rollingPaperId = findRollingPaperId(session = session),
            session = ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MILLIS, SEND_BUFFER_SIZE_LIMIT)
        )
    }

    override fun handleTextMessage(
        session: WebSocketSession,
        message: TextMessage
    ) {
        val payload = try {
            objectMapper.readTree(message.payload)
        } catch (exception: JsonProcessingException) {
            session.close(CloseStatus.BAD_DATA)
            return
        }
        val response = RollingPaperRealtimeMessageResponse(
            userSeq = findUserSeq(session = session),
            payload = payload
        )
        val textMessage = TextMessage(objectMapper.writeValueAsString(response))
        val rollingPaperId = findRollingPaperId(session = session)
        val otherSessions = sessionRegistry.findOtherSessions(
            rollingPaperId = rollingPaperId,
            sessionId = session.id
        )
        otherSessions.forEach {
            sendMessage(
                rollingPaperId = rollingPaperId,
                session = it,
                message = textMessage
            )
        }
    }

    override fun afterConnectionClosed(
        session: WebSocketSession,
        status: CloseStatus
    ) {
        sessionRegistry.leaveSession(
            rollingPaperId = findRollingPaperId(session = session),
            sessionId = session.id
        )
    }

    fun closeUserSessions(
        rollingPaperId: String,
        userSeq: Long
    ) {
        val userSessions = sessionRegistry.findSessions(rollingPaperId = rollingPaperId)
            .filter { findUserSeq(session = it) == userSeq }
        userSessions.forEach {
            closeSession(
                rollingPaperId = rollingPaperId,
                session = it,
                status = CloseStatus.POLICY_VIOLATION
            )
        }
    }

    fun closeRollingPaperSessions(rollingPaperId: String) {
        sessionRegistry.findSessions(rollingPaperId = rollingPaperId).forEach {
            closeSession(
                rollingPaperId = rollingPaperId,
                session = it,
                status = CloseStatus.POLICY_VIOLATION
            )
        }
    }

    private fun sendMessage(
        rollingPaperId: String,
        session: WebSocketSession,
        message: TextMessage
    ) {
        try {
            session.sendMessage(message)
        } catch (exception: SessionLimitExceededException) {
            closeSession(
                rollingPaperId = rollingPaperId,
                session = session,
                status = exception.status
            )
        } catch (exception: IOException) {
            closeSession(
                rollingPaperId = rollingPaperId,
                session = session,
                status = CloseStatus.SESSION_NOT_RELIABLE
            )
        } catch (exception: IllegalStateException) {
            closeSession(
                rollingPaperId = rollingPaperId,
                session = session,
                status = CloseStatus.SESSION_NOT_RELIABLE
            )
        }
    }

    private fun closeSession(
        rollingPaperId: String,
        session: WebSocketSession,
        status: CloseStatus
    ) {
        sessionRegistry.leaveSession(
            rollingPaperId = rollingPaperId,
            sessionId = session.id
        )
        try {
            session.close(status)
        } catch (exception: IOException) {
            return
        }
    }

    private fun findRollingPaperId(session: WebSocketSession): String {
        return session.attributes.getValue(ROLLING_PAPER_ID_ATTRIBUTE) as String
    }

    private fun findUserSeq(session: WebSocketSession): Long {
        return session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long
    }
}
