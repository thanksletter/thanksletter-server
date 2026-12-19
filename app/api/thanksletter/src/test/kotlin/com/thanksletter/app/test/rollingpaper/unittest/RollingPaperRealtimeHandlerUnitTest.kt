package com.thanksletter.app.test.rollingpaper.unittest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.ROLLING_PAPER_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeHandler
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeSessionRegistry
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import java.io.IOException
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.handler.SessionLimitExceededException

class RollingPaperRealtimeHandlerUnitTest : DescribeSpec(body = {
    val rollingPaperId = "rpAbc12345"
    val cursorMessage = TextMessage("{\"x\":120,\"y\":340}")

    fun createSession(
        sessionId: String,
        userSeq: Long
    ): WebSocketSession {
        val session = mockk<WebSocketSession>(relaxed = true)
        every { session.id } returns sessionId
        every { session.attributes } returns mutableMapOf<String, Any>(
            ROLLING_PAPER_ID_ATTRIBUTE to rollingPaperId,
            USER_SEQ_ATTRIBUTE to userSeq
        )
        return session
    }

    describe("롤링 페이퍼 실시간 메시지 전달") {
        lateinit var sessionRegistry: RollingPaperRealtimeSessionRegistry
        lateinit var handler: RollingPaperRealtimeHandler
        lateinit var sender: WebSocketSession
        lateinit var failedReceiver: WebSocketSession
        lateinit var receiver: WebSocketSession

        beforeEach {
            sessionRegistry = RollingPaperRealtimeSessionRegistry()
            handler = RollingPaperRealtimeHandler(
                sessionRegistry = sessionRegistry,
                objectMapper = ObjectMapper()
            )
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
            listOf(sender, failedReceiver, receiver).forEach {
                sessionRegistry.joinSession(
                    rollingPaperId = rollingPaperId,
                    session = it
                )
            }
        }

        context("수신자 한 명의 연결이 이미 종료되었으면") {
            it("그 연결을 종료하고 다른 수신자에게는 전달한다.") {
                every { failedReceiver.sendMessage(any()) } throws IllegalStateException()

                handler.handleMessage(sender, cursorMessage)

                verify { failedReceiver.close(CloseStatus.SESSION_NOT_RELIABLE) }
                verify { receiver.sendMessage(any()) }
                verify(exactly = 0) { sender.close(any()) }
                sessionRegistry.findSessions(rollingPaperId = rollingPaperId).map { it.id } shouldContainExactlyInAnyOrder listOf("sender", "receiver")
            }
        }

        context("수신자 한 명의 송신 한도를 초과하면") {
            it("그 연결을 한도 초과 상태로 종료한다.") {
                every { failedReceiver.sendMessage(any()) } throws SessionLimitExceededException("limit", CloseStatus.SESSION_NOT_RELIABLE)

                handler.handleMessage(sender, cursorMessage)

                verify { failedReceiver.close(CloseStatus.SESSION_NOT_RELIABLE) }
                verify { receiver.sendMessage(any()) }
            }
        }

        context("수신자에게 전송하다 입출력 오류가 발생하고 종료도 실패하면") {
            it("다른 수신자에게는 전달한다.") {
                every { failedReceiver.sendMessage(any()) } throws IOException()
                every { failedReceiver.close(any()) } throws IOException()

                handler.handleMessage(sender, cursorMessage)

                verify { receiver.sendMessage(any()) }
                verify(exactly = 0) { sender.close(any()) }
            }
        }
    }

    describe("롤링 페이퍼 실시간 연결 종료") {
        context("멤버 한 명의 연결을 종료하면") {
            it("그 멤버의 연결만 종료한다.") {
                val sessionRegistry = RollingPaperRealtimeSessionRegistry()
                val handler = RollingPaperRealtimeHandler(
                    sessionRegistry = sessionRegistry,
                    objectMapper = ObjectMapper()
                )
                val owner = createSession(
                    sessionId = "owner",
                    userSeq = 1L
                )
                val member = createSession(
                    sessionId = "member",
                    userSeq = 2L
                )
                every { member.close(any()) } just runs
                listOf(owner, member).forEach {
                    sessionRegistry.joinSession(
                        rollingPaperId = rollingPaperId,
                        session = it
                    )
                }

                handler.closeUserSessions(
                    rollingPaperId = rollingPaperId,
                    userSeq = 2L
                )

                verify { member.close(CloseStatus.POLICY_VIOLATION) }
                verify(exactly = 0) { owner.close(any()) }
                sessionRegistry.findSessions(rollingPaperId = rollingPaperId).map { it.id } shouldContainExactlyInAnyOrder listOf("owner")
            }
        }
    }
})
