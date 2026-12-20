package com.thanksletter.app.core.rollingpaper.presentation

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.websocket.WebSocketConnectionHandler
import com.thanksletter.app.common.websocket.WebSocketExecutors
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorAttributes.ROLLING_PAPER_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorEventType.CLOSE_LOGIN_SESSION
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorEventType.CLOSE_MEMBER
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorEventType.CLOSE_ROLLING_PAPER
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorEventType.CLOSE_USER
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorEventType.MESSAGE
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperCursorMessageResponse
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.log
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.memory.core.rollingpaper.RollingPaperCursorEventRepository
import jakarta.annotation.PostConstruct
import java.util.UUID
import org.springframework.dao.DataAccessException
import org.springframework.stereotype.Component
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession

@Component
class RollingPaperCursorHandler(
    private val sessionRegistry: RollingPaperCursorSessionRegistry,
    private val tokenQueryUseCase: TokenQueryUseCase,
    private val rollingPaperQueryUseCase: RollingPaperQueryUseCase,
    private val cursorEventRepository: RollingPaperCursorEventRepository,
    private val objectMapper: ObjectMapper
) : WebSocketConnectionHandler<RollingPaperCursorConnection>(
    executors = WebSocketExecutors(
        sendCoreThreadCount = 16,
        sendMaxThreadCount = 256,
        sendThreadNamePrefix = "rolling-paper-cursor-send-",
        revalidationThreadNamePrefix = "rolling-paper-cursor-revalidation-"
    )
) {

    private val instanceId = UUID.randomUUID().toString()

    @PostConstruct
    fun subscribeEvents() {
        cursorEventRepository.subscribe { receiveEvent(event = it) }
    }

    override fun afterConnectionEstablished(session: WebSocketSession) {
        openConnection(
            session = session,
            connection = RollingPaperCursorConnection(
                session = session,
                rollingPaperId = session.attributes.getValue(ROLLING_PAPER_ID_ATTRIBUTE) as String,
                userSeq = session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
                loginSessionId = session.attributes.getValue(LOGIN_SESSION_ID_ATTRIBUTE) as String,
                sendExecutor = sendExecutor,
                onSendFailure = { closeUnreliableConnection(connection = it) },
                connectedAt = System.currentTimeMillis()
            )
        )
    }

    override fun handleTextMessage(
        session: WebSocketSession,
        message: TextMessage
    ) {
        val connection = findConnection(session = session)?.takeIf { it.active } ?: return
        if (!connection.allowMessage(now = System.currentTimeMillis())) {
            closeConnection(
                connection = connection,
                status = CloseStatus.POLICY_VIOLATION
            )
            return
        }
        val payload = try {
            objectMapper.readTree(message.payload)
        } catch (exception: JsonProcessingException) {
            closeConnection(
                connection = connection,
                status = CloseStatus.BAD_DATA
            )
            return
        }
        val response = RollingPaperCursorMessageResponse(
            userSeq = connection.userSeq,
            payload = payload
        )
        val responseMessage = objectMapper.writeValueAsString(response)
        deliverMessage(
            rollingPaperId = connection.rollingPaperId,
            senderConnectionId = connection.id,
            message = responseMessage
        )
        publishEvent(
            event = RollingPaperCursorEvent(
                type = MESSAGE,
                instanceId = instanceId,
                rollingPaperId = connection.rollingPaperId,
                connectionId = connection.id,
                message = responseMessage
            )
        )
    }

    override fun afterConnectionClosed(
        session: WebSocketSession,
        status: CloseStatus
    ) {
        sessionRegistry.leaveConnection(
            rollingPaperId = session.attributes.getValue(ROLLING_PAPER_ID_ATTRIBUTE) as String,
            connectionId = session.id
        )
    }

    fun closeUserSessions(
        rollingPaperId: String,
        userSeq: Long
    ) {
        closeMemberConnections(
            rollingPaperId = rollingPaperId,
            userSeq = userSeq
        )
        publishEvent(
            event = RollingPaperCursorEvent(
                type = CLOSE_MEMBER,
                instanceId = instanceId,
                rollingPaperId = rollingPaperId,
                userSeq = userSeq
            )
        )
    }

    fun closeRollingPaperSessions(rollingPaperId: String) {
        closeConnections(connections = sessionRegistry.findConnections(rollingPaperId = rollingPaperId))
        publishEvent(
            event = RollingPaperCursorEvent(
                type = CLOSE_ROLLING_PAPER,
                instanceId = instanceId,
                rollingPaperId = rollingPaperId
            )
        )
    }

    fun closeLoginSessionSessions(
        userSeq: Long,
        loginSessionId: String
    ) {
        closeLoginSessionConnections(
            userSeq = userSeq,
            loginSessionId = loginSessionId
        )
        publishEvent(
            event = RollingPaperCursorEvent(
                type = CLOSE_LOGIN_SESSION,
                instanceId = instanceId,
                userSeq = userSeq,
                loginSessionId = loginSessionId
            )
        )
    }

    fun closeAllUserSessions(userSeq: Long) {
        closeConnections(connections = sessionRegistry.findAllConnections().filter { it.userSeq == userSeq })
        publishEvent(
            event = RollingPaperCursorEvent(
                type = CLOSE_USER,
                instanceId = instanceId,
                userSeq = userSeq
            )
        )
    }

    private fun receiveEvent(event: String) {
        val cursorEvent = try {
            objectMapper.readValue(event, RollingPaperCursorEvent::class.java)
        } catch (exception: JsonProcessingException) {
            return
        }
        if (cursorEvent.instanceId == instanceId) {
            return
        }
        applyEvent(event = cursorEvent)
    }

    private fun applyEvent(event: RollingPaperCursorEvent) {
        when (event.type) {
            MESSAGE -> deliverMessage(
                rollingPaperId = event.rollingPaperId.orEmpty(),
                senderConnectionId = event.connectionId.orEmpty(),
                message = event.message.orEmpty()
            )
            CLOSE_ROLLING_PAPER -> closeConnections(
                connections = sessionRegistry.findConnections(rollingPaperId = event.rollingPaperId.orEmpty())
            )
            CLOSE_MEMBER -> closeMemberConnections(
                rollingPaperId = event.rollingPaperId.orEmpty(),
                userSeq = event.userSeq ?: return
            )
            CLOSE_LOGIN_SESSION -> closeLoginSessionConnections(
                userSeq = event.userSeq ?: return,
                loginSessionId = event.loginSessionId.orEmpty()
            )
            CLOSE_USER -> closeConnections(
                connections = sessionRegistry.findAllConnections().filter { it.userSeq == event.userSeq }
            )
        }
    }

    private fun deliverMessage(
        rollingPaperId: String,
        senderConnectionId: String,
        message: String
    ) {
        val receivers = sessionRegistry.findConnections(rollingPaperId = rollingPaperId)
            .filter { it.active && it.id != senderConnectionId }
        sendMessage(
            receivers = receivers,
            message = message
        )
    }

    private fun closeMemberConnections(
        rollingPaperId: String,
        userSeq: Long
    ) {
        closeConnections(
            connections = sessionRegistry.findConnections(rollingPaperId = rollingPaperId)
                .filter { it.userSeq == userSeq }
        )
    }

    private fun closeLoginSessionConnections(
        userSeq: Long,
        loginSessionId: String
    ) {
        closeConnections(
            connections = sessionRegistry.findAllConnections()
                .filter { it.userSeq == userSeq && it.loginSessionId == loginSessionId }
        )
    }

    private fun publishEvent(event: RollingPaperCursorEvent) {
        try {
            cursorEventRepository.publish(event = objectMapper.writeValueAsString(event))
        } catch (exception: DataAccessException) {
            log.warn("롤링 페이퍼 커서 공유 이벤트 발행에 실패했습니다. type={}", event.type, exception)
        }
    }

    override fun findConnection(session: WebSocketSession): RollingPaperCursorConnection? {
        return sessionRegistry.findConnection(
            rollingPaperId = session.attributes.getValue(ROLLING_PAPER_ID_ATTRIBUTE) as String,
            connectionId = session.id
        )
    }

    override fun findAllConnections(): List<RollingPaperCursorConnection> {
        return sessionRegistry.findAllConnections()
    }

    override fun joinConnection(connection: RollingPaperCursorConnection) {
        sessionRegistry.joinConnection(connection = connection)
    }

    override fun leaveConnection(connection: RollingPaperCursorConnection) {
        sessionRegistry.leaveConnection(
            rollingPaperId = connection.rollingPaperId,
            connectionId = connection.id
        )
    }

    override fun validateConnection(connection: RollingPaperCursorConnection) {
        tokenQueryUseCase.validateLoginSession(
            userSeq = connection.userSeq,
            sessionId = connection.loginSessionId
        )
        rollingPaperQueryUseCase.validateRollingPaperCursorParticipant(
            rollingPaperId = connection.rollingPaperId,
            tlUser = ThanksLetterUser.of(
                userSeq = connection.userSeq,
                sessionId = connection.loginSessionId
            )
        )
    }
}
