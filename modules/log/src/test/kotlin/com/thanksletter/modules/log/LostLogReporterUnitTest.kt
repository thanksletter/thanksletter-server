package com.thanksletter.modules.log

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import org.apache.kafka.common.errors.TimeoutException

class LostLogReporterUnitTest : DescribeSpec({
    describe("전송하지 못한 로그 기록") {
        context("기록 간격 안에 여러 번 실패하면") {
            it("간격마다 한 번만 누적된 건수를 기록한다.") {
                val appender = ListAppender<ILoggingEvent>()
                appender.start()
                (log as Logger).addAppender(appender)
                val reporter = LostLogReporter(intervalMs = 1_000)

                listOf(1_000L, 1_100L, 1_200L, 2_000L).forEach { now ->
                    reporter.report(
                        cause = TimeoutException("시간 초과"),
                        now = now
                    )
                }

                (log as Logger).detachAppender(appender)
                appender.list.map { it.argumentArray.first() }.shouldContainExactly(1L, 3L)
            }
        }
    }
})
