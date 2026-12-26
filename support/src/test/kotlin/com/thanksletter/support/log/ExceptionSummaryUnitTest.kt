package com.thanksletter.support.log

import io.kotest.assertions.assertSoftly
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith

class ExceptionSummaryUnitTest : DescribeSpec(body = {
    describe(name = "예외 발생 위치 기록") {
        context(name = "예외 메시지에 토큰이 존재하면") {
            it(name = "메시지를 제외하고 예외 종류와 발생 위치만 기록한다.") {
                val cause = IllegalArgumentException("Duplicate entry 'secret-token'")
                val exception = IllegalStateException("secret-token", cause)

                val stackTrace = ExceptionSummary.describeStackTrace(exception = exception)

                assertSoftly {
                    stackTrace shouldStartWith IllegalArgumentException::class.java.name
                    stackTrace shouldContain IllegalStateException::class.java.name
                    stackTrace shouldContain "ExceptionSummaryUnitTest.kt"
                    stackTrace shouldNotContain "secret-token"
                }
            }
        }
    }
})
