package com.thanksletter.app.test.notification.integrationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEvent
import com.thanksletter.app.core.notification.presentation.NotificationConnectionEventType
import com.thanksletter.app.core.notification.presentation.NotificationSessionRegistry
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.app.test.rollingpaper.integrationtest.MessageListener
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.domain.user.TermsCode
import com.thanksletter.modules.auth.token.ThanksLetterToken
import java.net.URI
import java.net.http.HttpClient
import java.net.http.WebSocket
import java.net.http.WebSocketHandshakeException
import java.time.Duration
import java.util.concurrent.CompletionException
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.data.redis.core.StringRedisTemplate

@SpringBootTest(webEnvironment = RANDOM_PORT)
@DisplayName(value = "[IntegrationTest] 알림 실시간 연결 통합 테스트")
internal class NotificationConnectionHandlerIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val NOTE_SEQ = "15"
        private const val POLICY_VIOLATION_STATUS_CODE = 1_008
        private const val UNAUTHORIZED_STATUS_CODE = 401
        private const val FORBIDDEN_STATUS_CODE = 403
        private const val USER_CONNECTION_COUNT_LIMIT = 10
        private const val NOTIFICATION_CHANNEL = "notification"
        private const val OTHER_INSTANCE_ID = "other-instance"
        private const val CONNECTION_READY_TYPE = "CONNECTION_READY"
        private const val REGISTRATION_POLL_MILLIS = 20L
        private val RECEIVE_TIMEOUT: Duration = Duration.ofSeconds(5)
        private val SILENCE_TIMEOUT: Duration = Duration.ofMillis(500)
    }

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var notificationCommandService: NotificationCommandUseCase

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var sessionRegistry: NotificationSessionRegistry

    @Autowired
    private lateinit var redisTemplate: StringRedisTemplate

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    private val httpClient = HttpClient.newHttpClient()

    private val webSockets = mutableListOf<WebSocket>()

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(userSeq = SENDER_USER_SEQ, nickname = "지민")
        insertUserSocialAccount(userSeq = RECIPIENT_USER_SEQ, nickname = "민서")
        insertUserSocialAccount(userSeq = OTHER_USER_SEQ, nickname = "서준")
        val command = UserTermsAgreementCreateCommand(termsCodes = TermsCode.entries.toSet())
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        userCommandService.agreeTerms(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = command
        )
    }

    @AfterEach
    fun tearDown() {
        webSockets.forEach { it.abort() }
        webSockets.clear()
        awaitConnectionCount(count = 0)
    }

    @Test
    @DisplayName(value = "연결이 활성화되면 준비 완료 메시지를 보낸다.")
    fun connectionReadyMessageTest() {
        val listener = MessageListener()

        openWebSocket(
            token = issueToken(userSeq = RECIPIENT_USER_SEQ),
            listener = listener
        )

        val message = objectMapper.readTree(listener.receive(timeout = RECEIVE_TIMEOUT))
        assertAll(
            { assertEquals(CONNECTION_READY_TYPE, message.get("type").asText()) },
            { assertNull(message.get("notification")) }
        )
    }

    @Test
    @DisplayName(value = "알림이 저장되면 받는 사람의 모든 연결에 알림을 보내고 다른 사람에게는 보내지 않는다.")
    fun createdNotificationDeliveryTest() {
        val firstListener = MessageListener()
        val secondListener = MessageListener()
        val otherListener = MessageListener()
        connect(userSeq = RECIPIENT_USER_SEQ, listener = firstListener)
        connect(userSeq = RECIPIENT_USER_SEQ, listener = secondListener)
        connect(userSeq = OTHER_USER_SEQ, listener = otherListener)

        createNoteReceivedNotification()

        val message = objectMapper.readTree(firstListener.receive(timeout = RECEIVE_TIMEOUT))
        val notification = message.get("notification")
        assertAll(
            { assertEquals("NOTIFICATION_CREATED", message.get("type").asText()) },
            { assertEquals("NOTE_RECEIVED", notification.get("type").asText()) },
            { assertEquals("지민 님이 쪽지를 보냈어요.", notification.get("message").asText()) },
            { assertEquals(NOTE_SEQ, notification.get("targetId").asText()) },
            { assertFalse(notification.get("read").asBoolean()) },
            { assertNotNull(notification.get("notificationSeq")) },
            { assertNotNull(secondListener.receive(timeout = RECEIVE_TIMEOUT)) },
            { assertNull(otherListener.receive(timeout = SILENCE_TIMEOUT)) }
        )
    }

    @Test
    @DisplayName(value = "다른 서버에서 저장한 알림을 이 서버에 연결한 받는 사람에게 보낸다.")
    fun otherInstanceNotificationDeliveryTest() {
        val listener = MessageListener()
        connect(userSeq = RECIPIENT_USER_SEQ, listener = listener)
        val message = "{\"type\":\"NOTIFICATION_CREATED\",\"notification\":{\"notificationSeq\":7}}"

        publishOtherInstanceEvent(
            event = NotificationConnectionEvent(
                type = NotificationConnectionEventType.NOTIFICATION,
                instanceId = OTHER_INSTANCE_ID,
                userSeq = RECIPIENT_USER_SEQ,
                message = message
            )
        )

        assertEquals(objectMapper.readTree(message), objectMapper.readTree(listener.receive(timeout = RECEIVE_TIMEOUT)))
    }

    @Test
    @DisplayName(value = "로그아웃하면 그 로그인 세션의 연결만 종료된다.")
    fun loggedOutSessionCloseTest() {
        val loggedOutListener = MessageListener()
        val otherDeviceListener = MessageListener()
        val loggedOutToken = issueToken(userSeq = RECIPIENT_USER_SEQ)
        connect(token = loggedOutToken, listener = loggedOutListener)
        connect(userSeq = RECIPIENT_USER_SEQ, listener = otherDeviceListener)

        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = loggedOutToken.refreshToken)
        createNoteReceivedNotification()

        assertAll(
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, loggedOutListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) },
            { assertNotNull(otherDeviceListener.receive(timeout = RECEIVE_TIMEOUT)) },
            { assertFalse(otherDeviceListener.closedStatusCode.isDone) }
        )
    }

    @Test
    @DisplayName(value = "사용자의 모든 로그인 세션을 삭제하면 그 사용자의 모든 연결이 종료된다.")
    fun withdrawnUserSessionCloseTest() {
        val firstListener = MessageListener()
        val secondListener = MessageListener()
        connect(userSeq = RECIPIENT_USER_SEQ, listener = firstListener)
        connect(userSeq = RECIPIENT_USER_SEQ, listener = secondListener)

        tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = RECIPIENT_USER_SEQ)

        assertAll(
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, firstListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) },
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, secondListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) }
        )
    }

    @Test
    @DisplayName(value = "연결한 사용자가 메시지를 보내면 연결이 종료된다.")
    fun clientMessageCloseTest() {
        val listener = MessageListener()
        val webSocket = connect(userSeq = RECIPIENT_USER_SEQ, listener = listener)

        webSocket.sendText("{}", true).join()

        assertEquals(POLICY_VIOLATION_STATUS_CODE, listener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS))
    }

    @Test
    @DisplayName(value = "한 사용자의 연결이 허용된 개수를 초과하면 가장 먼저 활성화된 연결만 종료된다.")
    fun exceededUserConnectionCloseTest() {
        val token = issueToken(userSeq = RECIPIENT_USER_SEQ)
        val listeners = List(USER_CONNECTION_COUNT_LIMIT) { MessageListener() }
        listeners.forEach {
            connect(
                token = token,
                listener = it
            )
        }
        val newListener = MessageListener()

        openWebSocket(
            token = token,
            listener = newListener
        )

        assertEquals(POLICY_VIOLATION_STATUS_CODE, listeners.first().closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS))
        assertReady(listener = newListener)
        createNoteReceivedNotification()
        assertAll(
            { assertNotNull(newListener.receive(timeout = RECEIVE_TIMEOUT)) },
            { assertEquals(USER_CONNECTION_COUNT_LIMIT, countActiveConnections()) },
            { assertFalse(listeners.drop(1).any { it.closedStatusCode.isDone }) }
        )
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 사용자가 연결하면 403으로 거절된다.")
    fun termsNotAgreedConnectionTest() {
        val token = issueToken(userSeq = SENDER_USER_SEQ)

        val exception = assertThrows<CompletionException> {
            openWebSocket(
                token = token,
                listener = MessageListener()
            )
        }

        assertEquals(FORBIDDEN_STATUS_CODE, (exception.cause as WebSocketHandshakeException).response.statusCode())
    }

    @Test
    @DisplayName(value = "로그인하지 않은 사용자가 연결하면 401로 거절된다.")
    fun anonymousConnectionTest() {
        val exception = assertThrows<CompletionException> {
            httpClient.newWebSocketBuilder()
                .header("Origin", ALLOWED_ORIGIN)
                .buildAsync(notificationUri(), MessageListener())
                .join()
        }

        assertEquals(UNAUTHORIZED_STATUS_CODE, (exception.cause as WebSocketHandshakeException).response.statusCode())
    }

    private fun createNoteReceivedNotification() {
        val command = NotificationCreateCommand(
            userSeq = RECIPIENT_USER_SEQ,
            type = NOTE_RECEIVED,
            actorUserSeq = SENDER_USER_SEQ,
            targetId = NOTE_SEQ
        )
        notificationCommandService.createNotification(command = command)
    }

    private fun issueToken(userSeq: Long): ThanksLetterToken {
        val command = TokenIssueCommand(userSeq = userSeq)
        return tokenCommandService.issueToken(command = command)
    }

    private fun connect(
        userSeq: Long,
        listener: MessageListener
    ): WebSocket {
        return connect(
            token = issueToken(userSeq = userSeq),
            listener = listener
        )
    }

    private fun connect(
        token: ThanksLetterToken,
        listener: MessageListener
    ): WebSocket {
        val connectionCount = countActiveConnections()
        val webSocket = openWebSocket(
            token = token,
            listener = listener
        )
        awaitConnectionCount(count = connectionCount + 1)
        assertReady(listener = listener)
        return webSocket
    }

    private fun assertReady(listener: MessageListener) {
        val message = objectMapper.readTree(listener.receive(timeout = RECEIVE_TIMEOUT))
        assertEquals(CONNECTION_READY_TYPE, message.get("type").asText())
    }

    private fun openWebSocket(
        token: ThanksLetterToken,
        listener: MessageListener
    ): WebSocket {
        val webSocket = httpClient.newWebSocketBuilder()
            .header("Origin", ALLOWED_ORIGIN)
            .header("Cookie", "$ACCESS_TOKEN_COOKIE_NAME=${token.accessToken}")
            .buildAsync(notificationUri(), listener)
            .join()
        webSockets.add(webSocket)
        return webSocket
    }

    private fun countActiveConnections(): Int {
        return sessionRegistry.findAllConnections().count { it.active }
    }

    private fun awaitConnectionCount(count: Int) {
        val deadline = System.nanoTime() + RECEIVE_TIMEOUT.toNanos()
        while (countActiveConnections() != count) {
            check(System.nanoTime() < deadline) { "알림 연결이 등록되지 않았습니다." }
            Thread.sleep(REGISTRATION_POLL_MILLIS)
        }
    }

    private fun publishOtherInstanceEvent(event: NotificationConnectionEvent) {
        redisTemplate.convertAndSend(NOTIFICATION_CHANNEL, objectMapper.writeValueAsString(event))
    }

    private fun notificationUri(): URI {
        return URI.create("ws://localhost:$port/api/notifications/connections")
    }
}
