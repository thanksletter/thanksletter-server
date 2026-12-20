package com.thanksletter.app.test.rollingpaper.unittest

import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorConnection
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCursorSessionRegistry
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.core.spec.style.DescribeSpec
import io.mockk.every
import io.mockk.mockk
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

class RollingPaperCursorSessionRegistryUnitTest : DescribeSpec(body = {
    val rollingPaperId = "rpAbc12345"
    val repeatCount = 100_000

    describe("롤링 페이퍼 커서 공유 연결 조회") {
        context("마지막 연결이 등록되고 해제되는 동안 조회하면") {
            it("예외가 발생하지 않는다.") {
                val sessionRegistry = RollingPaperCursorSessionRegistry()
                val connection = mockk<RollingPaperCursorConnection>()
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

                try {
                    shouldNotThrowAny {
                        repeat(repeatCount) {
                            sessionRegistry.findConnections(rollingPaperId = rollingPaperId)
                            sessionRegistry.findAllConnections()
                        }
                    }
                } finally {
                    running.set(false)
                    joinAndLeave.join()
                }
            }
        }
    }
})
