package com.thanksletter.app.core.notification.presentation

import com.fasterxml.jackson.core.JsonProcessingException
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.websocket.WebSocketConnectionHandler
import com.thanksletter.app.common.websocket.WebSocketExecutors
import com.thanksletter.app.core.notification.application.dto.query.NotificationDto
import com.thanksletter.app.core.notification.presentation.NotificationConnectionAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.core.notification.presentation.NotificationConnectionAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEventType.CLOSE_LOGIN_SESSION
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEventType.CLOSE_USER
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEventType.NOTIFICATION
import com.thanksletter.app.core.notification.presentation.response.NotificationMessageResponse
import com.thanksletter.app.core.notification.presentation.response.NotificationResponse
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.log
import com.thanksletter.storage.memory.core.notification.NotificationEventRepository
import jakarta.annotation.PostConstruct
import java.util.UUID
import org.springframework.dao.DataAccessException
import org.springframework.stereotype.Component
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession

@Component
class NotificationConnectionHandler(
    private val sessionRegistry: NotificationSessionRegistry,
    private val tokenQueryUseCase: TokenQueryUseCase,
    private val notificationEventRepository: NotificationEventRepository,
    private val objectMapper: ObjectMapper
) : WebSocketConnectionHandler<NotificationConnection>(
    executors = WebSocketExecutors(
        sendCoreThreadCount = 8,
        sendMaxThreadCount = 128,
        sendThreadNamePrefix = "notification-send-",
        revalidationThreadNamePrefix = "notification-revalidation-"
    )
) {

    private val instanceId = UUID.randomUUID().toString()

    @PostConstruct
    fun subscribeEvents() {
        notificationEventRepository.subscribe { receiveEvent(event = it) }
    }

    override fun afterConnectionEstablished(session: WebSocketSession) {
        openConnection(
            session = session,
            connection = NotificationConnection(
                session = session,
                userSeq = session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
                loginSessionId = session.attributes.getValue(LOGIN_SESSION_ID_ATTRIBUTE) as String,
                sendExecutor = sendExecutor,
                onSendFailure = { closeUnreliableConnection(connection = it) },
                connectedAt = System.currentTimeMillis()
            )
        )
    }

    override fun afterConnectionActivated(connection: NotificationConnection) {
        val message = objectMapper.writeValueAsString(NotificationMessageResponse.ready())
        sendMessage(
            receivers = listOf(connection),
            message = message
        )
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

    override fun findConnection(session: WebSocketSession): NotificationConnection? {
        return sessionRegistry.findConnection(
            userSeq = session.attributes.getValue(USER_SEQ_ATTRIBUTE) as Long,
            connectionId = session.id
        )
    }

    override fun findAllConnections(): List<NotificationConnection> {
        return sessionRegistry.findAllConnections()
    }

    override fun joinConnection(connection: NotificationConnection) {
        sessionRegistry.joinConnection(connection = connection)
    }

    override fun leaveConnection(connection: NotificationConnection) {
        sessionRegistry.leaveConnection(
            userSeq = connection.userSeq,
            connectionId = connection.id
        )
    }

    override fun validateConnection(connection: NotificationConnection) {
        tokenQueryUseCase.validateLoginSession(
            userSeq = connection.userSeq,
            sessionId = connection.loginSessionId
        )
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
        sendMessage(
            receivers = sessionRegistry.findConnections(userSeq = userSeq).filter { it.active },
            message = message
        )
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

    private fun publishEvent(event: NotificationConnectionEvent) {
        try {
            notificationEventRepository.publish(event = objectMapper.writeValueAsString(event))
        } catch (exception: DataAccessException) {
            log.warn("알림 연결 이벤트 발행에 실패했습니다. type={}", event.type, exception)
        }
    }
}
