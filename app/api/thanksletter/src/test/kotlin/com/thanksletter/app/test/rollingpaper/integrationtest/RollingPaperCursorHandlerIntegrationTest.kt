package com.thanksletter.app.test.rollingpaper.integrationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorEvent
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorEventType
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorSessionRegistry
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.user.TermsCode
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS
import java.net.URI
import java.net.http.HttpClient
import java.net.http.WebSocket
import java.net.http.WebSocketHandshakeException
import java.time.Duration
import java.time.Instant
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
@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 커서 공유 통합 테스트")
internal class RollingPaperCursorHandlerIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val MEMBER_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val TERMS_NOT_AGREED_USER_SEQ = 4L
        private const val OTHER_ORIGIN = "https://other.example.com"
        private const val CURSOR_MESSAGE = "{\"x\":120,\"y\":340}"
        private const val INVALID_MESSAGE = "cursor"
        private const val BAD_DATA_STATUS_CODE = 1_007
        private const val POLICY_VIOLATION_STATUS_CODE = 1_008
        private const val FORBIDDEN_STATUS_CODE = 403
        private const val UNAUTHORIZED_STATUS_CODE = 401
        private const val TOO_BIG_STATUS_CODE = 1_009
        private const val MAX_MESSAGE_SIZE = 1_024
        private const val ROLLING_PAPER_CURSOR_CHANNEL = "rolling-paper-cursor"
        private const val OTHER_INSTANCE_ID = "other-instance"
        private const val REGISTRATION_POLL_MILLIS = 20L
        private val JOINED_AT: Instant = Instant.parse("2026-12-21T12:00:00Z")
        private val RECEIVE_TIMEOUT: Duration = Duration.ofSeconds(5)
        private val SILENCE_TIMEOUT: Duration = Duration.ofMillis(500)
    }

    @LocalServerPort
    private var port = 0

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Autowired
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var sessionRegistry: RollingPaperCursorSessionRegistry

    @Autowired
    private lateinit var redisTemplate: StringRedisTemplate

    private val httpClient = HttpClient.newHttpClient()

    private lateinit var rollingPaperId: String

    private lateinit var rollingPaperJoinCommand: RollingPaperJoinCommand

    private val webSockets = mutableListOf<WebSocket>()

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = OWNER_USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = MEMBER_USER_SEQ,
            nickname = "민서"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서준"
        )
        val userTermsAgreementCreateCommand = UserTermsAgreementCreateCommand(termsCodes = TermsCode.entries.toSet())
        listOf(OWNER_USER_SEQ, MEMBER_USER_SEQ, OTHER_USER_SEQ).forEach {
            userCommandService.agreeTerms(
                tlUser = createThanksLetterUser(userSeq = it),
                command = userTermsAgreementCreateCommand
            )
        }
        val rollingPaperCreateCommand = RollingPaperCreateCommand(
            userSeq = OWNER_USER_SEQ,
            paperType = GROUP,
            title = "생일",
            description = null,
            backgroundColor = CREAM,
            backgroundPattern = DOTS,
            password = null
        )
        rollingPaperId = rollingPaperCommandService.createRollingPaper(command = rollingPaperCreateCommand)
        rollingPaperJoinCommand = RollingPaperJoinCommand(
            shareToken = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId).shareToken,
            password = null,
            joinedAt = JOINED_AT
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )
    }

    @AfterEach
    fun tearDown() {
        webSockets.forEach { it.abort() }
        webSockets.clear()
        awaitConnectionCount(count = 0)
    }

    @Test
    @DisplayName(value = "멤버가 보낸 메시지를 같은 롤링 페이퍼에 연결한 다른 멤버가 작성자 번호와 함께 수신한다.")
    fun memberMessageRelayTest() {
        val ownerListener = MessageListener()
        val memberListener = MessageListener()
        val ownerWebSocket = connect(
            userSeq = OWNER_USER_SEQ,
            listener = ownerListener
        )
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = memberListener
        )

        ownerWebSocket.sendText(CURSOR_MESSAGE, true).join()

        val receivedMessage = objectMapper.readTree(memberListener.receive(timeout = RECEIVE_TIMEOUT))
        assertAll(
            { assertEquals(OWNER_USER_SEQ, receivedMessage.get("userSeq").asLong()) },
            { assertEquals(objectMapper.readTree(CURSOR_MESSAGE), receivedMessage.get("payload")) },
            { assertNull(ownerListener.receive(timeout = SILENCE_TIMEOUT)) }
        )
    }

    @Test
    @DisplayName(value = "JSON이 아닌 메시지를 보내면 연결이 종료된다.")
    fun invalidMessageCloseTest() {
        val listener = MessageListener()
        val webSocket = connect(
            userSeq = MEMBER_USER_SEQ,
            listener = listener
        )

        webSocket.sendText(INVALID_MESSAGE, true).join()

        assertEquals(BAD_DATA_STATUS_CODE, listener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS))
    }

    @Test
    @DisplayName(value = "만든 사람이 멤버를 내보내면 그 멤버의 연결이 종료된다.")
    fun removedMemberCloseTest() {
        val ownerListener = MessageListener()
        val memberListener = MessageListener()
        connect(
            userSeq = OWNER_USER_SEQ,
            listener = ownerListener
        )
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = memberListener
        )

        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            rollingPaperId = rollingPaperId,
            memberUserSeq = MEMBER_USER_SEQ
        )

        assertAll(
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, memberListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) },
            { assertFalse(ownerListener.closedStatusCode.isDone) }
        )
    }

    @Test
    @DisplayName(value = "멤버가 롤링 페이퍼를 나가면 그 멤버의 연결이 종료된다.")
    fun leftMemberCloseTest() {
        val memberListener = MessageListener()
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = memberListener
        )

        rollingPaperCommandService.leaveRollingPaper(
            tlUser = createThanksLetterUser(userSeq = MEMBER_USER_SEQ),
            rollingPaperId = rollingPaperId
        )

        assertEquals(POLICY_VIOLATION_STATUS_CODE, memberListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 삭제하면 모든 멤버의 연결이 종료된다.")
    fun deletedRollingPaperCloseTest() {
        val ownerListener = MessageListener()
        val memberListener = MessageListener()
        connect(
            userSeq = OWNER_USER_SEQ,
            listener = ownerListener
        )
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = memberListener
        )

        val command = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = Instant.now()
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, ownerListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) },
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, memberListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) }
        )
    }

    @Test
    @DisplayName(value = "로그아웃하면 그 로그인 세션의 연결만 종료된다.")
    fun loggedOutSessionCloseTest() {
        val ownerListener = MessageListener()
        val loggedOutListener = MessageListener()
        val otherDeviceListener = MessageListener()
        val ownerWebSocket = connect(
            userSeq = OWNER_USER_SEQ,
            listener = ownerListener
        )
        val loggedOutToken = issueToken(userSeq = MEMBER_USER_SEQ)
        connect(
            token = loggedOutToken,
            listener = loggedOutListener
        )
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = otherDeviceListener
        )

        tokenCommandService.deleteLoginSessionByRefreshToken(refreshToken = loggedOutToken.refreshToken)
        ownerWebSocket.sendText(CURSOR_MESSAGE, true).join()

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
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = firstListener
        )
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = secondListener
        )

        tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = MEMBER_USER_SEQ)

        assertAll(
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, firstListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) },
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, secondListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) }
        )
    }

    @Test
    @DisplayName(value = "허용된 크기보다 큰 메시지를 보내면 연결이 종료된다.")
    fun oversizedMessageCloseTest() {
        val listener = MessageListener()
        val webSocket = connect(
            userSeq = MEMBER_USER_SEQ,
            listener = listener
        )

        webSocket.sendText("\"${"a".repeat(MAX_MESSAGE_SIZE)}\"", true)

        assertEquals(TOO_BIG_STATUS_CODE, listener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS))
    }

    @Test
    @DisplayName(value = "다른 서버에 연결한 멤버의 메시지를 수신한다.")
    fun otherInstanceMessageRelayTest() {
        val listener = MessageListener()
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = listener
        )
        val message = "{\"userSeq\":$OWNER_USER_SEQ,\"payload\":$CURSOR_MESSAGE}"

        publishOtherInstanceEvent(
            event = RollingPaperCursorEvent(
                type = RollingPaperCursorEventType.MESSAGE,
                instanceId = OTHER_INSTANCE_ID,
                rollingPaperId = rollingPaperId,
                connectionId = "other-connection",
                message = message
            )
        )

        assertEquals(objectMapper.readTree(message), objectMapper.readTree(listener.receive(timeout = RECEIVE_TIMEOUT)))
    }

    @Test
    @DisplayName(value = "다른 서버에서 멤버를 내보내면 이 서버에 연결한 그 멤버의 연결이 종료된다.")
    fun otherInstanceMemberCloseTest() {
        val listener = MessageListener()
        connect(
            userSeq = MEMBER_USER_SEQ,
            listener = listener
        )

        publishOtherInstanceEvent(
            event = RollingPaperCursorEvent(
                type = RollingPaperCursorEventType.CLOSE_MEMBER,
                instanceId = OTHER_INSTANCE_ID,
                rollingPaperId = rollingPaperId,
                userSeq = MEMBER_USER_SEQ
            )
        )

        assertEquals(POLICY_VIOLATION_STATUS_CODE, listener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS))
    }

    @Test
    @DisplayName(value = "멤버가 아닌 사용자가 연결하면 403으로 거절된다.")
    fun nonMemberConnectionTest() {
        val exception = assertThrows<CompletionException> {
            connect(
                userSeq = OTHER_USER_SEQ,
                listener = MessageListener()
            )
        }

        assertEquals(FORBIDDEN_STATUS_CODE, handshakeStatusCode(exception = exception))
    }

    @Test
    @DisplayName(value = "약관에 동의하지 않은 멤버가 연결하면 403으로 거절된다.")
    fun termsNotAgreedMemberConnectionTest() {
        insertUserSocialAccount(
            userSeq = TERMS_NOT_AGREED_USER_SEQ,
            nickname = "하은"
        )
        rollingPaperCommandService.joinRollingPaperByShareToken(
            tlUser = createThanksLetterUser(userSeq = TERMS_NOT_AGREED_USER_SEQ),
            rollingPaperId = rollingPaperId,
            command = rollingPaperJoinCommand
        )

        val exception = assertThrows<CompletionException> {
            connect(
                userSeq = TERMS_NOT_AGREED_USER_SEQ,
                listener = MessageListener()
            )
        }

        assertEquals(FORBIDDEN_STATUS_CODE, handshakeStatusCode(exception = exception))
    }

    @Test
    @DisplayName(value = "로그인하지 않은 사용자가 연결하면 401로 거절된다.")
    fun anonymousConnectionTest() {
        val exception = assertThrows<CompletionException> {
            httpClient.newWebSocketBuilder()
                .header("Origin", ALLOWED_ORIGIN)
                .buildAsync(cursorUri(), MessageListener())
                .join()
        }

        assertEquals(UNAUTHORIZED_STATUS_CODE, handshakeStatusCode(exception = exception))
    }

    @Test
    @DisplayName(value = "허용하지 않은 출처에서 연결하면 403으로 거절된다.")
    fun otherOriginConnectionTest() {
        val command = TokenIssueCommand(userSeq = MEMBER_USER_SEQ)
        val accessToken = tokenCommandService.issueToken(command = command).accessToken

        val exception = assertThrows<CompletionException> {
            httpClient.newWebSocketBuilder()
                .header("Origin", OTHER_ORIGIN)
                .header("Cookie", "$ACCESS_TOKEN_COOKIE_NAME=$accessToken")
                .buildAsync(cursorUri(), MessageListener())
                .join()
        }

        assertEquals(FORBIDDEN_STATUS_CODE, handshakeStatusCode(exception = exception))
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
        val connectionCount = sessionRegistry.findConnections(rollingPaperId = rollingPaperId).count { it.active }
        val webSocket = httpClient.newWebSocketBuilder()
            .header("Origin", ALLOWED_ORIGIN)
            .header("Cookie", "$ACCESS_TOKEN_COOKIE_NAME=${token.accessToken}")
            .buildAsync(cursorUri(), listener)
            .join()
        webSockets.add(webSocket)
        awaitConnectionCount(count = connectionCount + 1)
        return webSocket
    }

    private fun awaitConnectionCount(count: Int) {
        val deadline = System.nanoTime() + RECEIVE_TIMEOUT.toNanos()
        while (sessionRegistry.findConnections(rollingPaperId = rollingPaperId).count { it.active } != count) {
            check(System.nanoTime() < deadline) { "커서 공유 연결이 등록되지 않았습니다." }
            Thread.sleep(REGISTRATION_POLL_MILLIS)
        }
    }

    private fun publishOtherInstanceEvent(event: RollingPaperCursorEvent) {
        redisTemplate.convertAndSend(ROLLING_PAPER_CURSOR_CHANNEL, objectMapper.writeValueAsString(event))
    }

    private fun cursorUri(): URI {
        return URI.create("ws://localhost:$port/api/rolling-papers/$rollingPaperId/cursors")
    }

    private fun handshakeStatusCode(exception: CompletionException): Int {
        return (exception.cause as WebSocketHandshakeException).response.statusCode()
    }
}
