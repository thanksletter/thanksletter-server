package com.thanksletter.app.core.rollingpaper.presentation

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ACCESS_TOKEN_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ROLLING_PAPER_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeEventType.CLOSE_LOGIN_SESSION
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeEventType.CLOSE_MEMBER
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeEventType.CLOSE_ROLLING_PAPER
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeEventType.CLOSE_USER
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeEventType.MESSAGE
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperRealtimeMessageResponse
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.log
import com.thanksletter.modules.api.exception.BusinessException
import com.thanksletter.storage.memory.core.rollingpaper.RollingPaperRealtimeEventRepository
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import jakarta.websocket.Session
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import org.springframework.dao.DataAccessException
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.scheduling.concurrent.CustomizableThreadFactory
import org.springframework.stereotype.Component
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.PingMessage
import org.springframework.web.socket.PongMessage
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.adapter.NativeWebSocketSession
import org.springframework.web.socket.handler.TextWebSocketHandler

@Component
class RollingPaperRealtimeHandler(
    private val sessionRegistry: RollingPaperRealtimeSessionRegistry,
    private val tokenQueryUseCase: TokenQueryUseCase,
    private val rollingPaperQueryUseCase: RollingPaperQueryUseCase,
    private val realtimeEventRepository: RollingPaperRealtimeEventRepository,
    private val objectMapper: ObjectMapper
) : TextWebSocketHandler() {

    companion object {
        private const val SEND_THREAD_COUNT = 16
        private const val SEND_THREAD_NAME_PREFIX = "rolling-paper-realtime-send-"
        private const val BLOCKING_SEND_TIMEOUT_PROPERTY = "org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT"
        private const val BLOCKING_SEND_TIMEOUT_MILLIS = 1_000L
        private const val PING_INTERVAL_MILLIS = 20_000L
        private const val MESSAGE_SIZE_LIMIT = 1_024
    }

    private val instanceId = UUID.randomUUID().toString()

    private val sendExecutor: ExecutorService = Executors.newFixedThreadPool(
        SEND_THREAD_COUNT,
        CustomizableThreadFactory(SEND_THREAD_NAME_PREFIX)
    )

    @PostConstruct
    fun subscribeEvents() {
        realtimeEventRepository.subscribe { receiveEvent(event = it) }
    }

    @PreDestroy
    fun shutdownSendExecutor() {
        sendExecutor.shutdownNow()
    }

    override fun afterConnectionEstablished(session: WebSocketSession) {
        session.textMessageSizeLimit = MESSAGE_SIZE_LIMIT
        session.binaryMessageSizeLimit = MESSAGE_SIZE_LIMIT
        setBlockingSendTimeout(session = session)
        val connection = RollingPaperRealtimeConnection(
            session = session,
            rollingPaperId = session.attributes.getValue(ROLLING_PAPER_ID_ATTRIBUTE) as String,
            userSeq = session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
            loginSessionId = session.attributes.getValue(LOGIN_SESSION_ID_ATTRIBUTE) as String,
            sendExecutor = sendExecutor,
            onSendFailure = { closeConnection(connection = it, status = CloseStatus.SESSION_NOT_RELIABLE) },
            connectedAt = System.currentTimeMillis()
        )
        sessionRegistry.joinConnection(connection = connection)
        try {
            val tlUser = tokenQueryUseCase.findLoginUserByAccessToken(
                accessToken = session.attributes[ACCESS_TOKEN_ATTRIBUTE] as String?
            )
            rollingPaperQueryUseCase.validateRollingPaperRealtimeMember(
                rollingPaperId = connection.rollingPaperId,
                tlUser = tlUser
            )
        } catch (exception: BusinessException) {
            closeConnection(
                connection = connection,
                status = CloseStatus.POLICY_VIOLATION
            )
        }
    }

    override fun handleTextMessage(
        session: WebSocketSession,
        message: TextMessage
    ) {
        val connection = findConnection(session = session) ?: return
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
        val response = RollingPaperRealtimeMessageResponse(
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
            event = RollingPaperRealtimeEvent(
                type = MESSAGE,
                instanceId = instanceId,
                rollingPaperId = connection.rollingPaperId,
                connectionId = connection.id,
                message = responseMessage
            )
        )
    }

    override fun handlePongMessage(
        session: WebSocketSession,
        message: PongMessage
    ) {
        findConnection(session = session)?.receivePong(now = System.currentTimeMillis())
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

    @Scheduled(fixedDelay = PING_INTERVAL_MILLIS)
    fun pingConnections() {
        val now = System.currentTimeMillis()
        sessionRegistry.findAllConnections().forEach {
            if (it.isPongExpired(now = now) || !it.send(message = PingMessage())) {
                closeConnection(
                    connection = it,
                    status = CloseStatus.SESSION_NOT_RELIABLE
                )
            }
        }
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
            event = RollingPaperRealtimeEvent(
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
            event = RollingPaperRealtimeEvent(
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
            event = RollingPaperRealtimeEvent(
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
            event = RollingPaperRealtimeEvent(
                type = CLOSE_USER,
                instanceId = instanceId,
                userSeq = userSeq
            )
        )
    }

    private fun receiveEvent(event: String) {
        val realtimeEvent = try {
            objectMapper.readValue(event, RollingPaperRealtimeEvent::class.java)
        } catch (exception: JsonProcessingException) {
            return
        }
        if (realtimeEvent.instanceId == instanceId) {
            return
        }
        applyEvent(event = realtimeEvent)
    }

    private fun applyEvent(event: RollingPaperRealtimeEvent) {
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
            .filter { it.id != senderConnectionId }
        if (receivers.isEmpty()) {
            return
        }
        val textMessage = TextMessage(message.toByteArray())
        receivers.forEach {
            if (!it.send(message = textMessage)) {
                closeConnection(
                    connection = it,
                    status = CloseStatus.SESSION_NOT_RELIABLE
                )
            }
        }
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

    private fun closeConnections(connections: List<RollingPaperRealtimeConnection>) {
        connections.forEach {
            closeConnection(
                connection = it,
                status = CloseStatus.POLICY_VIOLATION
            )
        }
    }

    private fun closeConnection(
        connection: RollingPaperRealtimeConnection,
        status: CloseStatus
    ) {
        sessionRegistry.leaveConnection(
            rollingPaperId = connection.rollingPaperId,
            connectionId = connection.id
        )
        connection.close(status = status)
    }

    private fun publishEvent(event: RollingPaperRealtimeEvent) {
        try {
            realtimeEventRepository.publish(event = objectMapper.writeValueAsString(event))
        } catch (exception: DataAccessException) {
            log.warn("롤링 페이퍼 실시간 이벤트 발행에 실패했습니다. type={}", event.type, exception)
        }
    }

    private fun findConnection(session: WebSocketSession): RollingPaperRealtimeConnection? {
        return sessionRegistry.findConnection(
            rollingPaperId = session.attributes.getValue(ROLLING_PAPER_ID_ATTRIBUTE) as String,
            connectionId = session.id
        )
    }

    private fun setBlockingSendTimeout(session: WebSocketSession) {
        val nativeSession = (session as? NativeWebSocketSession)?.getNativeSession(Session::class.java) ?: return
        nativeSession.userProperties[BLOCKING_SEND_TIMEOUT_PROPERTY] = BLOCKING_SEND_TIMEOUT_MILLIS
    }
}
