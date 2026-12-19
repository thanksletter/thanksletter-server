package com.thanksletter.app.test.rollingpaper.unittest

import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeConnection
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperRealtimeSessionRegistry
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class RollingPaperRealtimeSessionRegistryUnitTest : DescribeSpec(body = {
    val rollingPaperId = "rpAbc12345"
    val repeatCount = 100_000

    describe("롤링 페이퍼 실시간 연결 조회") {
        context("마지막 연결이 등록되고 해제되는 동안 조회하면") {
            it("예외가 발생하지 않는다.") {
                val sessionRegistry = RollingPaperRealtimeSessionRegistry()
                val connection = mockk<RollingPaperRealtimeConnection>()
                every { connection.id } returns "connection"
                every { connection.rollingPaperId } returns rollingPaperId
                val running = AtomicBoolean(true)
                val joinAndLeave = thread {
                    while (running.get()) {
                        sessionRegistry.joinConnection(connection = connection)
                        sessionRegistry.leaveConnection(
                            rollingPaperId = rollingPaperId,
                            connectionId = "connection"
                        )
                    }
                }

                shouldNotThrowAny {
                    repeat(repeatCount) {
                        sessionRegistry.findConnections(rollingPaperId = rollingPaperId)
                        sessionRegistry.findAllConnections()
                    }
                }
                running.set(false)
                joinAndLeave.join()
            }
        }
    }
})
