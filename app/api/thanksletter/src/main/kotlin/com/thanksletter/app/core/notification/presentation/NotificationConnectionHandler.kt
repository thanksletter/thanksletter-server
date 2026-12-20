package com.thanksletter.app.core.notification.presentation

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.core.notification.application.dto.NotificationDto
import com.thanksletter.app.core.notification.presentation.NotificationConnectionAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.core.notification.presentation.NotificationConnectionAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEventType.CLOSE_LOGIN_SESSION
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEventType.CLOSE_USER
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEventType.NOTIFICATION
import com.thanksletter.app.core.notification.presentation.response.NotificationMessageResponse
import com.thanksletter.app.core.notification.presentation.response.NotificationResponse
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.log
import com.thanksletter.modules.api.exception.BusinessException
import com.thanksletter.storage.memory.core.notification.NotificationEventRepository
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import jakarta.websocket.Session
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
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
class NotificationConnectionHandler(
    private val sessionRegistry: NotificationSessionRegistry,
    private val tokenQueryUseCase: TokenQueryUseCase,
    private val notificationEventRepository: NotificationEventRepository,
    private val objectMapper: ObjectMapper
) : TextWebSocketHandler() {

    companion object {
        private const val SEND_CORE_THREAD_COUNT = 8
        private const val SEND_MAX_THREAD_COUNT = 128
        private const val SEND_THREAD_KEEP_ALIVE_SECONDS = 60L
        private const val REVALIDATION_INTERVAL_MILLIS = 60_000L
        private const val REVALIDATION_THREAD_NAME_PREFIX = "notification-revalidation-"
        private const val SEND_THREAD_NAME_PREFIX = "notification-send-"
        private const val BLOCKING_SEND_TIMEOUT_PROPERTY = "org.apache.tomcat.websocket.BLOCKING_SEND_TIMEOUT"
        private const val BLOCKING_SEND_TIMEOUT_MILLIS = 1_000L
        private const val PING_INTERVAL_MILLIS = 20_000L
        private const val MESSAGE_SIZE_LIMIT = 1_024
    }

    private val instanceId = UUID.randomUUID().toString()

    private val sendExecutor = ThreadPoolExecutor(
        SEND_CORE_THREAD_COUNT,
        SEND_MAX_THREAD_COUNT,
        SEND_THREAD_KEEP_ALIVE_SECONDS,
        TimeUnit.SECONDS,
        SynchronousQueue(),
        CustomizableThreadFactory(SEND_THREAD_NAME_PREFIX)
    )

    private val revalidationExecutor = Executors.newSingleThreadExecutor(
        CustomizableThreadFactory(REVALIDATION_THREAD_NAME_PREFIX)
    )

    private val revalidating = AtomicBoolean()

    @PostConstruct
    fun subscribeEvents() {
        notificationEventRepository.subscribe { receiveEvent(event = it) }
    }

    @PreDestroy
    fun shutdownExecutors() {
        sendExecutor.shutdownNow()
        revalidationExecutor.shutdownNow()
    }

    override fun afterConnectionEstablished(session: WebSocketSession) {
        session.textMessageSizeLimit = MESSAGE_SIZE_LIMIT
        session.binaryMessageSizeLimit = MESSAGE_SIZE_LIMIT
        setBlockingSendTimeout(session = session)
        val connection = NotificationConnection(
            session = session,
            userSeq = session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
            loginSessionId = session.attributes.getValue(LOGIN_SESSION_ID_ATTRIBUTE) as String,
            sendExecutor = sendExecutor,
            onSendFailure = { closeConnection(connection = it, status = CloseStatus.SESSION_NOT_RELIABLE) },
            connectedAt = System.currentTimeMillis()
        )
        sessionRegistry.joinConnection(connection = connection)
        if (validateConnection(connection = connection)) {
            connection.activate()
        }
    }

    override fun handleTextMessage(
        session: WebSocketSession,
        message: TextMessage
    ) {
        val connection = findConnection(session = session) ?: return
        closeConnection(
            connection = connection,
            status = CloseStatus.POLICY_VIOLATION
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
            userSeq = session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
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

    @Scheduled(fixedDelay = REVALIDATION_INTERVAL_MILLIS)
    fun scheduleRevalidation() {
        if (!revalidating.compareAndSet(false, true)) {
            return
        }
        try {
            revalidationExecutor.execute {
                try {
                    revalidateConnections()
                } finally {
                    revalidating.set(false)
                }
            }
        } catch (exception: RejectedExecutionException) {
            revalidating.set(false)
        }
    }

    fun sendNotification(
        userSeq: Long,
        notification: NotificationDto
    ) {
        val response = NotificationMessageResponse.created(
            notification = NotificationResponse.from(notification = notification)
        )
        val message = objectMapper.writeValueAsString(response)
        deliverMessage(
            userSeq = userSeq,
            message = message
        )
        publishEvent(
            event = NotificationConnectionEvent(
                type = NOTIFICATION,
                instanceId = instanceId,
                userSeq = userSeq,
                message = message
            )
        )
    }

    fun closeLoginSessionConnections(
        userSeq: Long,
        loginSessionId: String
    ) {
        closeMatchingConnections(
            userSeq = userSeq,
            loginSessionId = loginSessionId
        )
        publishEvent(
            event = NotificationConnectionEvent(
                type = CLOSE_LOGIN_SESSION,
                instanceId = instanceId,
                userSeq = userSeq,
                loginSessionId = loginSessionId
            )
        )
    }

    fun closeUserConnections(userSeq: Long) {
        closeConnections(connections = sessionRegistry.findConnections(userSeq = userSeq))
        publishEvent(
            event = NotificationConnectionEvent(
                type = CLOSE_USER,
                instanceId = instanceId,
                userSeq = userSeq
            )
        )
    }

    private fun revalidateConnections() {
        sessionRegistry.findAllConnections()
            .filter { it.active }
            .forEach {
                try {
                    validateConnection(connection = it)
                } catch (exception: DataAccessException) {
                    log.warn("알림 연결의 로그인 상태를 다시 확인하지 못했습니다. connectionId={}", it.id, exception)
                }
            }
    }

    private fun receiveEvent(event: String) {
        val connectionEvent = try {
            objectMapper.readValue(event, NotificationConnectionEvent::class.java)
        } catch (exception: JsonProcessingException) {
            return
        }
        if (connectionEvent.instanceId == instanceId) {
            return
        }
        when (connectionEvent.type) {
            NOTIFICATION -> deliverMessage(
                userSeq = connectionEvent.userSeq,
                message = connectionEvent.message.orEmpty()
            )
            CLOSE_LOGIN_SESSION -> closeMatchingConnections(
                userSeq = connectionEvent.userSeq,
                loginSessionId = connectionEvent.loginSessionId.orEmpty()
            )
            CLOSE_USER -> closeConnections(connections = sessionRegistry.findConnections(userSeq = connectionEvent.userSeq))
        }
    }

    private fun deliverMessage(
        userSeq: Long,
        message: String
    ) {
        val receivers = sessionRegistry.findConnections(userSeq = userSeq).filter { it.active }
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

    private fun closeMatchingConnections(
        userSeq: Long,
        loginSessionId: String
    ) {
        closeConnections(
            connections = sessionRegistry.findConnections(userSeq = userSeq)
                .filter { it.loginSessionId == loginSessionId }
        )
    }

    private fun closeConnections(connections: List<NotificationConnection>) {
        connections.forEach {
            closeConnection(
                connection = it,
                status = CloseStatus.POLICY_VIOLATION
            )
        }
    }

    private fun closeConnection(
        connection: NotificationConnection,
        status: CloseStatus
    ) {
        sessionRegistry.leaveConnection(
            userSeq = connection.userSeq,
            connectionId = connection.id
        )
        connection.close(status = status)
    }

    private fun publishEvent(event: NotificationConnectionEvent) {
        try {
            notificationEventRepository.publish(event = objectMapper.writeValueAsString(event))
        } catch (exception: DataAccessException) {
            log.warn("알림 연결 이벤트 발행에 실패했습니다. type={}", event.type, exception)
        }
    }

    private fun validateConnection(connection: NotificationConnection): Boolean {
        try {
            tokenQueryUseCase.validateLoginSession(
                userSeq = connection.userSeq,
                sessionId = connection.loginSessionId
            )
            return true
        } catch (exception: BusinessException) {
            closeConnection(
                connection = connection,
                status = CloseStatus.POLICY_VIOLATION
            )
            return false
        }
    }

    private fun findConnection(session: WebSocketSession): NotificationConnection? {
        return sessionRegistry.findConnection(
            userSeq = session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
            connectionId = session.id
        )
    }

    private fun setBlockingSendTimeout(session: WebSocketSession) {
        val nativeSession = (session as? NativeWebSocketSession)?.getNativeSession(Session::class.java) ?: return
        nativeSession.userProperties[BLOCKING_SEND_TIMEOUT_PROPERTY] = BLOCKING_SEND_TIMEOUT_MILLIS
    }
}
