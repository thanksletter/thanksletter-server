package com.thanksletter.app.test.rollingpaper.unittest

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.thanksletter.app.common.websocket.WebSocketSessionAttributes.LOGIN_SESSION_ID_ATTRIBUTE
import com.thanksletter.app.common.websocket.WebSocketSessionAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.websocket.RollingPaperCursorEvent
import com.thanksletter.app.core.rollingpaper.websocket.RollingPaperCursorHandler
import com.thanksletter.app.core.rollingpaper.websocket.RollingPaperCursorHandshakeInterceptor.Companion.ROLLING_PAPER_ID_ATTRIBUTE
import com.thanksletter.app.core.rollingpaper.websocket.RollingPaperCursorSessionRegistry
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.rollingpaper.RollingPaperCursorEventType
import com.thanksletter.storage.memory.core.rollingpaper.RollingPaperCursorEventRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.verify
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketSession

class RollingPaperCursorHandlerUnitTest : DescribeSpec(body = {
    val rollingPaperId = "rpAbc12345"
    val cursorMessage = TextMessage("{\"x\":120,\"y\":340}")
    val objectMapper = jacksonObjectMapper()
    val sendTimeoutMillis = 1_000L
    val messageCountLimit = 20
    val userConnectionCountLimit = 10

    fun createSession(
        sessionId: String,
        userSeq: Long,
        connectedRollingPaperId: String = rollingPaperId
    ): WebSocketSession {
        val session = mockk<WebSocketSession>(relaxed = true)
        every { session.id } returns sessionId
        every { session.isOpen } returns true
        every { session.attributes } returns mutableMapOf<String, Any>(
            ROLLING_PAPER_ID_ATTRIBUTE to connectedRollingPaperId,
            USER_SEQ_ATTRIBUTE to userSeq,
            LOGIN_SESSION_ID_ATTRIBUTE to "login-$sessionId"
        )
        return session
    }

    lateinit var sessionRegistry: RollingPaperCursorSessionRegistry
    lateinit var tokenQueryUseCase: TokenQueryUseCase
    lateinit var rollingPaperQueryUseCase: RollingPaperQueryUseCase
    lateinit var cursorEventRepository: RollingPaperCursorEventRepository
    lateinit var handler: RollingPaperCursorHandler
    val eventListener = slot<(String) -> Unit>()
    val publishedEvents = mutableListOf<String>()

    beforeEach {
        publishedEvents.clear()
        sessionRegistry = RollingPaperCursorSessionRegistry()
        tokenQueryUseCase = mockk(relaxed = true)
        rollingPaperQueryUseCase = mockk(relaxed = true)
        cursorEventRepository = mockk(relaxed = true)
        every { cursorEventRepository.subscribe(listener = capture(eventListener)) } returns Unit
        every { cursorEventRepository.publish(event = capture(publishedEvents)) } returns Unit
        handler = RollingPaperCursorHandler(
            sessionRegistry = sessionRegistry,
            tokenQueryUseCase = tokenQueryUseCase,
            rollingPaperQueryUseCase = rollingPaperQueryUseCase,
            cursorEventRepository = cursorEventRepository,
            objectMapper = objectMapper
        )
        handler.subscribeEvents()
    }

    afterEach {
        handler.shutdownExecutors()
    }

    describe("롤링 페이퍼 커서 공유 연결 등록") {
        context("등록하는 사이에 로그인 세션이 삭제되었으면") {
            it("연결을 종료하고 등록하지 않는다.") {
                val session = createSession(
                    sessionId = "member",
                    userSeq = 2L
                )
                every {
                    tokenQueryUseCase.validateLoginSession(
                        userSeq = 2L,
                        sessionId = "login-member"
                    )
                } throws UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)

                handler.afterConnectionEstablished(session)

                verify { session.close(CloseStatus.POLICY_VIOLATION) }
                sessionRegistry.findConnections(rollingPaperId = rollingPaperId).shouldBeEmpty()
            }
        }

        context("권한을 확인하는 동안 다른 멤버가 메시지를 보내면") {
            it("확인이 끝나지 않은 연결에는 전달하지 않는다.") {
                val sender = createSession(
                    sessionId = "sender",
                    userSeq = 1L
                )
                val pending = createSession(
                    sessionId = "pending",
                    userSeq = 2L
                )
                handler.afterConnectionEstablished(sender)
                every {
                    rollingPaperQueryUseCase.validateRollingPaperCursorParticipant(
                        rollingPaperId = rollingPaperId,
                        tlUser = match { it.userSeq == 2L }
                    )
                } answers { handler.handleMessage(sender, cursorMessage) }

                handler.afterConnectionEstablished(pending)

                delay(timeMillis = sendTimeoutMillis / 10)
                verify(exactly = 0) { pending.sendMessage(any()) }
            }
        }

        context("연결한 뒤 로그인 세션이 삭제되었으면") {
            it("주기적으로 다시 확인할 때 연결을 종료한다.") {
                val session = createSession(
                    sessionId = "member",
                    userSeq = 2L
                )
                handler.afterConnectionEstablished(session)
                every {
                    tokenQueryUseCase.validateLoginSession(
                        userSeq = 2L,
                        sessionId = "login-member"
                    )
                } throws UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)

                handler.scheduleRevalidation()

                verify(timeout = sendTimeoutMillis) { session.close(CloseStatus.POLICY_VIOLATION) }
                sessionRegistry.findConnections(rollingPaperId = rollingPaperId).shouldBeEmpty()
            }

            it("스케줄러 스레드가 아닌 전용 스레드에서 다시 확인한다.") {
                val session = createSession(
                    sessionId = "member",
                    userSeq = 2L
                )
                handler.afterConnectionEstablished(session)
                val validationThreadName = CompletableFuture<String>()
                every {
                    tokenQueryUseCase.validateLoginSession(
                        userSeq = 2L,
                        sessionId = "login-member"
                    )
                } answers { validationThreadName.complete(Thread.currentThread().name) }

                handler.scheduleRevalidation()

                validationThreadName.get(sendTimeoutMillis, TimeUnit.MILLISECONDS) shouldStartWith "rolling-paper-cursor-revalidation-"
            }
        }

        context("이전 재확인이 끝나지 않았으면") {
            it("이번 재확인을 건너뛴다.") {
                val session = createSession(
                    sessionId = "member",
                    userSeq = 2L
                )
                handler.afterConnectionEstablished(session)
                val validationStarted = CountDownLatch(1)
                val validationReleased = CountDownLatch(1)
                every {
                    tokenQueryUseCase.validateLoginSession(
                        userSeq = 2L,
                        sessionId = "login-member"
                    )
                } answers {
                    validationStarted.countDown()
                    validationReleased.await(sendTimeoutMillis, TimeUnit.MILLISECONDS)
                }

                handler.scheduleRevalidation()
                validationStarted.await(sendTimeoutMillis, TimeUnit.MILLISECONDS)
                handler.scheduleRevalidation()
                validationReleased.countDown()

                verify(timeout = sendTimeoutMillis, exactly = 2) {
                    tokenQueryUseCase.validateLoginSession(
                        userSeq = 2L,
                        sessionId = "login-member"
                    )
                }
            }
        }
    }

    describe("롤링 페이퍼 커서 공유 연결 개수 제한") {
        context("한 사용자의 연결이 허용된 개수를 초과하면") {
            it("롤링 페이퍼가 달라도 가장 먼저 활성화된 연결만 종료한다.") {
                val sessions = (1..userConnectionCountLimit + 1).map {
                    createSession(
                        sessionId = "session-$it",
                        userSeq = 1L,
                        connectedRollingPaperId = "rollingPaper-$it"
                    )
                }

                sessions.forEach { handler.afterConnectionEstablished(it) }

                verify(exactly = 1) { sessions.first().close(CloseStatus.POLICY_VIOLATION) }
                sessionRegistry.findAllConnections().map { it.id } shouldContainExactlyInAnyOrder sessions.drop(1).map { it.id }
            }

            it("다른 사용자의 연결은 유지한다.") {
                val otherSession = createSession(
                    sessionId = "other",
                    userSeq = 2L
                )
                handler.afterConnectionEstablished(otherSession)

                repeat(userConnectionCountLimit + 1) {
                    handler.afterConnectionEstablished(
                        createSession(
                            sessionId = "session-$it",
                            userSeq = 1L
                        )
                    )
                }

                verify(exactly = 0) { otherSession.close(any()) }
            }
        }

        context("한 사용자가 허용된 개수보다 많은 연결을 동시에 등록하면") {
            it("허용된 개수만 유지한다.") {
                val sessions = (1..userConnectionCountLimit * 5).map {
                    createSession(
                        sessionId = "session-$it",
                        userSeq = 1L
                    )
                }
                val executor = Executors.newFixedThreadPool(sessions.size)
                val ready = CountDownLatch(1)

                try {
                    val registrations = sessions.map {
                        executor.submit {
                            ready.await()
                            handler.afterConnectionEstablished(it)
                        }
                    }
                    ready.countDown()
                    registrations.forEach { it.get(sendTimeoutMillis * 10, TimeUnit.MILLISECONDS) }
                } finally {
                    executor.shutdownNow()
                }

                sessionRegistry.findAllConnections().size shouldBe userConnectionCountLimit
            }
        }

        context("로그인 상태를 확인하고 있는 연결이 있으면") {
            it("그 연결을 개수에 포함하지 않는다.") {
                val sessions = (1..userConnectionCountLimit).map {
                    createSession(
                        sessionId = "session-$it",
                        userSeq = 1L
                    )
                }
                sessions.dropLast(1).forEach { handler.afterConnectionEstablished(it) }
                every {
                    tokenQueryUseCase.validateLoginSession(
                        userSeq = 1L,
                        sessionId = "login-rejected"
                    )
                } answers {
                    handler.afterConnectionEstablished(sessions.last())
                    throw UserTypeException.from(codeAndMessage = LOGIN_REQUIRED)
                }

                handler.afterConnectionEstablished(
                    createSession(
                        sessionId = "rejected",
                        userSeq = 1L
                    )
                )

                sessionRegistry.findAllConnections().map { it.id } shouldContainExactlyInAnyOrder sessions.map { it.id }
            }
        }

        context("로그인 상태를 확인하는 동안 새 연결이 종료되면") {
            it("기존 연결을 종료하지 않는다.") {
                val sessions = (1..userConnectionCountLimit).map {
                    createSession(
                        sessionId = "session-$it",
                        userSeq = 1L
                    )
                }
                sessions.forEach { handler.afterConnectionEstablished(it) }
                every {
                    tokenQueryUseCase.validateLoginSession(
                        userSeq = 1L,
                        sessionId = "login-closed"
                    )
                } answers {
                    handler.closeLoginSessionSessions(
                        userSeq = 1L,
                        loginSessionId = "login-closed"
                    )
                }

                handler.afterConnectionEstablished(
                    createSession(
                        sessionId = "closed",
                        userSeq = 1L
                    )
                )

                sessionRegistry.findAllConnections().map { it.id } shouldContainExactlyInAnyOrder sessions.map { it.id }
            }
        }

        context("기존 연결을 종료하는 동안 새 연결을 등록하면") {
            it("종료 중인 연결을 개수에 포함하지 않는다.") {
                val sessions = (1..userConnectionCountLimit + 1).map {
                    createSession(
                        sessionId = "session-$it",
                        userSeq = 1L
                    )
                }
                sessions.dropLast(1).forEach { handler.afterConnectionEstablished(it) }
                mockkObject(sessionRegistry)
                every {
                    sessionRegistry.leaveConnection(
                        rollingPaperId = rollingPaperId,
                        connectionId = "session-2"
                    )
                } answers {
                    callOriginal()
                    handler.afterConnectionEstablished(sessions.last())
                }

                handler.afterConnectionClosed(sessions[1], CloseStatus.NORMAL)

                sessions.forEach { verify(exactly = 0) { it.close(any()) } }
                sessionRegistry.findAllConnections().size shouldBe userConnectionCountLimit
            }
        }

        context("허용된 개수만큼 연결한 뒤 연결 하나가 종료되면") {
            it("새 연결을 등록해도 기존 연결을 종료하지 않는다.") {
                val sessions = (1..userConnectionCountLimit + 1).map {
                    createSession(
                        sessionId = "session-$it",
                        userSeq = 1L
                    )
                }
                sessions.dropLast(1).forEach { handler.afterConnectionEstablished(it) }
                handler.afterConnectionClosed(sessions[1], CloseStatus.NORMAL)

                handler.afterConnectionEstablished(sessions.last())

                sessions.forEach { verify(exactly = 0) { it.close(any()) } }
                sessionRegistry.findAllConnections().size shouldBe userConnectionCountLimit
            }
        }
    }

    describe("롤링 페이퍼 커서 공유 메시지 전달") {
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
            listOf(sender, failedReceiver, receiver).forEach { session -> handler.afterConnectionEstablished(session) }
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

                val event = objectMapper.readValue(publishedEvents.single(), RollingPaperCursorEvent::class.java)
                event.type shouldBe RollingPaperCursorEventType.CURSOR_MOVED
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
                val event = RollingPaperCursorEvent(
                    type = RollingPaperCursorEventType.CURSOR_MOVED,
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

        context("1초 안에 허용된 개수보다 많은 메시지를 보내면") {
            it("보낸 멤버의 연결을 종료한다.") {
                repeat(messageCountLimit + 1) { handler.handleMessage(sender, cursorMessage) }

                verify { sender.close(CloseStatus.POLICY_VIOLATION) }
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

    describe("롤링 페이퍼 커서 공유 연결 종료") {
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
