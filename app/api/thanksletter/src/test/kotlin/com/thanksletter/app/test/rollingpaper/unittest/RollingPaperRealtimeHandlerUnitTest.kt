package com.thanksletter.app.test.rollingpaper.unittest

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ACCESS_TOKEN_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ROLLING_PAPER_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeEvent
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeEventType
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeHandler
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeSessionRegistry
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.memory.core.rollingpaper.RollingPaperRealtimeEventRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.io.IOException
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession

class RollingPaperRealtimeHandlerUnitTest : DescribeSpec(body = {
    val rollingPaperId = "rpAbc12345"
    val cursorMessage = TextMessage("{\"x\":120,\"y\":340}")
    val objectMapper = jacksonObjectMapper()
    val sendTimeoutMillis = 1_000L

    fun createSession(
        sessionId: String,
        userSeq: Long
    ): WebSocketSession {
        val session = mockk<WebSocketSession>(relaxed = true)
        every { session.id } returns sessionId
        every { session.isOpen } returns true
        every { session.attributes } returns mutableMapOf<String, Any>(
            ROLLING_PAPER_ID_ATTRIBUTE to rollingPaperId,
            USER_SEQ_ATTRIBUTE to userSeq,
            LOGIN_SESSION_ID_ATTRIBUTE to "login-$sessionId",
            ACCESS_TOKEN_ATTRIBUTE to "token-$sessionId"
        )
        return session
    }

    lateinit var sessionRegistry: RollingPaperRealtimeSessionRegistry
    lateinit var tokenQueryUseCase: TokenQueryUseCase
    lateinit var realtimeEventRepository: RollingPaperRealtimeEventRepository
    lateinit var handler: RollingPaperRealtimeHandler
    val eventListener = slot<(String) -> Unit>()
    val publishedEvents = mutableListOf<String>()

    beforeEach {
        publishedEvents.clear()
        sessionRegistry = RollingPaperRealtimeSessionRegistry()
        tokenQueryUseCase = mockk()
        every { tokenQueryUseCase.findLoginUserByAccessToken(accessToken = any()) } returns ThanksLetterUser.of(
            userSeq = 1L,
            sessionId = "login"
        )
        realtimeEventRepository = mockk(relaxed = true)
        every { realtimeEventRepository.subscribe(listener = capture(eventListener)) } returns Unit
        every { realtimeEventRepository.publish(event = capture(publishedEvents)) } returns Unit
        handler = RollingPaperRealtimeHandler(
            sessionRegistry = sessionRegistry,
            tokenQueryUseCase = tokenQueryUseCase,
            rollingPaperQueryUseCase = mockk<RollingPaperQueryUseCase>(relaxed = true),
            realtimeEventRepository = realtimeEventRepository,
            objectMapper = objectMapper
        )
        handler.subscribeEvents()
    }

    afterEach {
        handler.shutdownSendExecutor()
    }

    describe("롤링 페이퍼 실시간 연결 등록") {
        context("등록하는 사이에 로그인 세션이 삭제되었으면") {
            it("연결을 종료하고 등록하지 않는다.") {
                val session = createSession(
                    sessionId = "member",
                    userSeq = 2L
                )
                every { tokenQueryUseCase.findLoginUserByAccessToken(accessToken = any()) } throws UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)

                handler.afterConnectionEstablished(session)

                verify { session.close(CloseStatus.POLICY_VIOLATION) }
                sessionRegistry.findConnections(rollingPaperId = rollingPaperId).shouldBeEmpty()
            }
        }
    }

    describe("롤링 페이퍼 실시간 메시지 전달") {
        lateinit var sender: WebSocketSession
        lateinit var failedReceiver: WebSocketSession
        lateinit var receiver: WebSocketSession

        beforeEach {
            sender = createSession(
                sessionId = "sender",
                userSeq = 1L
            )
            failedReceiver = createSession(
                sessionId = "failed",
                userSeq = 2L
            )
            receiver = createSession(
                sessionId = "receiver",
                userSeq = 3L
            )
            listOf(sender, failedReceiver, receiver).forEach { handler.afterConnectionEstablished(it) }
        }

        context("수신자 한 명에게 전송하다 입출력 오류가 발생하면") {
            it("그 연결만 종료하고 다른 수신자에게는 전달한다.") {
                every { failedReceiver.sendMessage(any()) } throws IOException()

                handler.handleMessage(sender, cursorMessage)

                verify(timeout = sendTimeoutMillis) { failedReceiver.close(CloseStatus.SESSION_NOT_RELIABLE) }
                verify(timeout = sendTimeoutMillis) { receiver.sendMessage(any()) }
                verify(exactly = 0) { sender.close(any()) }
                sessionRegistry.findConnections(rollingPaperId = rollingPaperId).map { it.id } shouldContainExactlyInAnyOrder listOf("sender", "receiver")
            }
        }

        context("메시지를 보내면") {
            it("다른 서버에 전달할 이벤트를 발행한다.") {
                handler.handleMessage(sender, cursorMessage)

                val event = objectMapper.readValue(publishedEvents.single(), RollingPaperRealtimeEvent::class.java)
                event.type shouldBe RollingPaperRealtimeEventType.MESSAGE
                event.connectionId shouldBe "sender"
            }
        }

        context("이 서버가 발행한 이벤트를 다시 수신하면") {
            it("중복으로 전달하지 않는다.") {
                handler.handleMessage(sender, cursorMessage)

                eventListener.captured(publishedEvents.single())

                verify(timeout = sendTimeoutMillis, exactly = 1) { receiver.sendMessage(any()) }
            }
        }

        context("다른 서버가 발행한 메시지 이벤트를 수신하면") {
            it("이 서버의 연결에 전달한다.") {
                val event = RollingPaperRealtimeEvent(
                    type = RollingPaperRealtimeEventType.MESSAGE,
                    instanceId = "other-instance",
                    rollingPaperId = rollingPaperId,
                    connectionId = "other-connection",
                    message = "{\"userSeq\":9,\"payload\":{}}"
                )

                eventListener.captured(objectMapper.writeValueAsString(event))

                verify(timeout = sendTimeoutMillis) { sender.sendMessage(any()) }
                verify(timeout = sendTimeoutMillis) { receiver.sendMessage(any()) }
            }
        }

        context("등록이 해제된 연결에서 메시지를 보내면") {
            it("전달하지 않는다.") {
                handler.closeUserSessions(
                    rollingPaperId = rollingPaperId,
                    userSeq = 1L
                )

                handler.handleMessage(sender, cursorMessage)

                verify(exactly = 0) { receiver.sendMessage(any()) }
            }
        }
    }

    describe("롤링 페이퍼 실시간 연결 종료") {
        context("멤버 한 명의 연결을 종료하면") {
            it("그 멤버의 연결만 종료한다.") {
                val owner = createSession(
                    sessionId = "owner",
                    userSeq = 1L
                )
                val member = createSession(
                    sessionId = "member",
                    userSeq = 2L
                )
                listOf(owner, member).forEach { handler.afterConnectionEstablished(it) }

                handler.closeUserSessions(
                    rollingPaperId = rollingPaperId,
                    userSeq = 2L
                )

                verify { member.close(CloseStatus.POLICY_VIOLATION) }
                verify(exactly = 0) { owner.close(any()) }
                sessionRegistry.findConnections(rollingPaperId = rollingPaperId).map { it.id } shouldContainExactlyInAnyOrder listOf("owner")
            }
        }
    }
})
