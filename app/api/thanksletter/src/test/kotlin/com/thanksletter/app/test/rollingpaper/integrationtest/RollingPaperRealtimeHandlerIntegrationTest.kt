package com.thanksletter.app.test.rollingpaper.integrationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.app.core.user.presentation.LoginCookieFactory.ACCESS_TOKEN_COOKIE_NAME
import java.net.URI
import java.net.http.HttpClient
import java.net.http.WebSocket
import java.net.http.WebSocketHandshakeException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CompletionException
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort

@SpringBootTest(webEnvironment = RANDOM_PORT)
@DisplayName(value = "[IntegrationTest] 롤링 페이퍼 실시간 표시 통합 테스트")
internal class RollingPaperRealtimeHandlerIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val OWNER_USER_SEQ = 1L
        private const val MEMBER_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val OTHER_ORIGIN = "https://other.example.com"
        private const val CURSOR_MESSAGE = "{\"x\":120,\"y\":340}"
        private const val INVALID_MESSAGE = "cursor"
        private const val BAD_DATA_STATUS_CODE = 1_007
        private const val POLICY_VIOLATION_STATUS_CODE = 1_008
        private const val FORBIDDEN_STATUS_CODE = 403
        private const val UNAUTHORIZED_STATUS_CODE = 401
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
    private lateinit var objectMapper: ObjectMapper

    private val httpClient = HttpClient.newHttpClient()

    private val webSockets = mutableListOf<WebSocket>()

    @BeforeEach
    fun setUp() {
        val rollingPaperSeq = insertRollingPaper(
            rollingPaperId = ROLLING_PAPER_ID,
            userSeq = OWNER_USER_SEQ,
            deleted = false
        )
        updateRollingPaperTypeToGroup(rollingPaperId = ROLLING_PAPER_ID)
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = OWNER_USER_SEQ
        )
        insertRollingPaperMember(
            rollingPaperSeq = rollingPaperSeq,
            userSeq = MEMBER_USER_SEQ
        )
    }

    @AfterEach
    fun tearDown() {
        webSockets.forEach { it.abort() }
        webSockets.clear()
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
            rollingPaperId = ROLLING_PAPER_ID,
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
            rollingPaperId = ROLLING_PAPER_ID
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

        rollingPaperCommandService.deleteRollingPaper(
            tlUser = createThanksLetterUser(userSeq = OWNER_USER_SEQ),
            command = RollingPaperDeleteCommand(
                rollingPaperId = ROLLING_PAPER_ID,
                deletedAt = Instant.now()
            )
        )

        assertAll(
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, ownerListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) },
            { assertEquals(POLICY_VIOLATION_STATUS_CODE, memberListener.closedStatusCode.get(RECEIVE_TIMEOUT.toSeconds(), TimeUnit.SECONDS)) }
        )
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
    @DisplayName(value = "로그인하지 않은 사용자가 연결하면 401로 거절된다.")
    fun anonymousConnectionTest() {
        val exception = assertThrows<CompletionException> {
            httpClient.newWebSocketBuilder()
                .header("Origin", ALLOWED_ORIGIN)
                .buildAsync(realtimeUri(), MessageListener())
                .join()
        }

        assertEquals(UNAUTHORIZED_STATUS_CODE, handshakeStatusCode(exception = exception))
    }

    @Test
    @DisplayName(value = "허용하지 않은 출처에서 연결하면 403으로 거절된다.")
    fun otherOriginConnectionTest() {
        val accessToken = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = MEMBER_USER_SEQ)).accessToken

        val exception = assertThrows<CompletionException> {
            httpClient.newWebSocketBuilder()
                .header("Origin", OTHER_ORIGIN)
                .header("Cookie", "$ACCESS_TOKEN_COOKIE_NAME=$accessToken")
                .buildAsync(realtimeUri(), MessageListener())
                .join()
        }

        assertEquals(FORBIDDEN_STATUS_CODE, handshakeStatusCode(exception = exception))
    }

    private fun connect(
        userSeq: Long,
        listener: MessageListener
    ): WebSocket {
        val accessToken = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = userSeq)).accessToken
        val webSocket = httpClient.newWebSocketBuilder()
            .header("Origin", ALLOWED_ORIGIN)
            .header("Cookie", "$ACCESS_TOKEN_COOKIE_NAME=$accessToken")
            .buildAsync(realtimeUri(), listener)
            .join()
        webSockets.add(webSocket)
        return webSocket
    }

    private fun realtimeUri(): URI {
        return URI.create("ws://localhost:$port/api/rolling-papers/$ROLLING_PAPER_ID/realtime")
    }

    private fun handshakeStatusCode(exception: CompletionException): Int {
        return (exception.cause as WebSocketHandshakeException).response.statusCode()
    }
}
