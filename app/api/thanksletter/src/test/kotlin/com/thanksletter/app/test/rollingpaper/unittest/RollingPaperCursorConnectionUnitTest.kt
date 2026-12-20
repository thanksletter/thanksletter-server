package com.thanksletter.app.test.rollingpaper.unittest

import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorConnection
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.IOException
import java.util.concurrent.Executor
import java.util.concurrent.RejectedExecutionException
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession

class RollingPaperCursorConnectionUnitTest : DescribeSpec(body = {
    val connectedAt = 0L
    val sendBufferSizeLimit = 65_536
    val messageCountLimit = 20
    val messageCount = 100
    val messageWindowMillis = 1_000L
    val pongTimeoutMillis = 60_000L
    val immediateExecutor = Executor { it.run() }
    val pausedExecutor = Executor { }

    fun createSession(): WebSocketSession {
        val session = mockk<WebSocketSession>(relaxed = true)
        every { session.id } returns "session"
        return session
    }

    fun createConnection(
        session: WebSocketSession,
        sendExecutor: Executor,
        onSendFailure: (RollingPaperCursorConnection) -> Unit = {}
    ): RollingPaperCursorConnection {
        return RollingPaperCursorConnection(
            session = session,
            rollingPaperId = "rpAbc12345",
            userSeq = 1L,
            loginSessionId = "login",
            sendExecutor = sendExecutor,
            onSendFailure = onSendFailure,
            connectedAt = connectedAt
        )
    }

    describe("롤링 페이퍼 커서 공유 메시지 송신") {
        context("보내지 못한 메시지가 송신 한도를 넘으면") {
            it("메시지를 거절한다.") {
                val connection = createConnection(
                    session = createSession(),
                    sendExecutor = pausedExecutor
                )

                connection.send(message = TextMessage("a".repeat(sendBufferSizeLimit).toByteArray())) shouldBe true
                connection.send(message = TextMessage("a".toByteArray())) shouldBe false
            }
        }

        context("다음 전송 작업을 예약할 수 없으면") {
            it("연결을 종료하지 않고 남은 메시지를 이어서 전송한다.") {
                val session = createSession()
                val tasks = mutableListOf<Runnable>()
                var failed = false
                val connection = createConnection(
                    session = session,
                    sendExecutor = Executor {
                        if (tasks.isNotEmpty()) {
                            throw RejectedExecutionException()
                        }
                        tasks.add(it)
                    },
                    onSendFailure = { failed = true }
                )
                repeat(times = messageCount) { connection.send(message = TextMessage("a".toByteArray())) }

                tasks.first().run()

                failed shouldBe false
                verify(exactly = messageCount) { session.sendMessage(any()) }
            }
        }

        context("전송 중 입출력 오류가 발생하면") {
            it("송신 실패를 알린다.") {
                val session = createSession()
                every { session.sendMessage(any()) } throws IOException()
                var failedConnection: RollingPaperCursorConnection? = null
                val connection = createConnection(
                    session = session,
                    sendExecutor = immediateExecutor,
                    onSendFailure = { failedConnection = it }
                )

                connection.send(message = TextMessage("{}".toByteArray()))

                failedConnection shouldBe connection
            }
        }

        context("연결을 종료한 뒤 메시지를 보내면") {
            it("전송하지 않는다.") {
                val session = createSession()
                val connection = createConnection(
                    session = session,
                    sendExecutor = immediateExecutor
                )
                connection.close(status = CloseStatus.POLICY_VIOLATION)

                connection.send(message = TextMessage("{}".toByteArray()))

                verify(exactly = 0) { session.sendMessage(any()) }
            }
        }
    }

    describe("롤링 페이퍼 커서 공유 연결 종료") {
        context("연결을 두 번 종료하면") {
            it("세션은 한 번만 종료한다.") {
                val session = createSession()
                val connection = createConnection(
                    session = session,
                    sendExecutor = immediateExecutor
                )

                connection.close(status = CloseStatus.POLICY_VIOLATION)
                connection.close(status = CloseStatus.POLICY_VIOLATION)

                verify(exactly = 1) { session.close(any()) }
            }
        }
    }

    describe("롤링 페이퍼 커서 공유 메시지 빈도 제한") {
        context("1초 안에 허용된 개수보다 많이 보내면") {
            it("초과한 메시지를 거절한다.") {
                val connection = createConnection(
                    session = createSession(),
                    sendExecutor = immediateExecutor
                )

                val allowed = (1..messageCountLimit).map { connection.allowMessage(now = connectedAt) }

                allowed.all { it } shouldBe true
                connection.allowMessage(now = connectedAt) shouldBe false
            }
        }

        context("1초가 지나면") {
            it("다시 허용한다.") {
                val connection = createConnection(
                    session = createSession(),
                    sendExecutor = immediateExecutor
                )
                repeat(messageCountLimit + 1) { connection.allowMessage(now = connectedAt) }

                connection.allowMessage(now = connectedAt + messageWindowMillis) shouldBe true
            }
        }
    }

    describe("롤링 페이퍼 커서 공유 연결 응답 확인") {
        context("Pong 응답이 제한 시간보다 오래 없으면") {
            it("만료된 연결로 판단한다.") {
                val connection = createConnection(
                    session = createSession(),
                    sendExecutor = immediateExecutor
                )

                connection.isPongExpired(now = connectedAt + pongTimeoutMillis + 1) shouldBe true
            }
        }

        context("Pong 응답을 받으면") {
            it("응답 시각부터 다시 계산한다.") {
                val connection = createConnection(
                    session = createSession(),
                    sendExecutor = immediateExecutor
                )

                connection.receivePong(now = pongTimeoutMillis)

                connection.isPongExpired(now = connectedAt + pongTimeoutMillis + 1) shouldBe false
            }
        }
    }
})
