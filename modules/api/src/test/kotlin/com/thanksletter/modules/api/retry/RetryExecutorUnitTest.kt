package com.thanksletter.modules.api.retry

import com.thanksletter.modules.api.retry.RetryExecutor.executeWithRetry
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.longs.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import java.time.Duration

class RetryExecutorUnitTest : DescribeSpec(body = {
    describe(name = "요청 재시도") {
        context(name = "첫 요청이 성공하면") {
            it(name = "재시도하지 않고 결과를 반환한다.") {
                var requestCount = 0

                val result = executeWithRetry(isRetryable = { true }) {
                    requestCount++
                    "success"
                }

                assertSoftly {
                    result shouldBe "success"
                    requestCount shouldBe 1
                }
            }
        }

        context(name = "재시도 대상인 오류가 한 번 발생하면") {
            it(name = "100ms 이상 대기한 뒤 재시도한 결과를 반환한다.") {
                var requestCount = 0
                val startedAt = System.nanoTime()

                val result = executeWithRetry(isRetryable = { true }) {
                    requestCount++
                    if (requestCount == 1) {
                        throw IllegalStateException()
                    }
                    "success"
                }

                val elapsedMillis = Duration.ofNanos(System.nanoTime() - startedAt).toMillis()
                assertSoftly {
                    result shouldBe "success"
                    requestCount shouldBe 2
                    elapsedMillis shouldBeGreaterThanOrEqual 100L
                }
            }
        }

        context(name = "재시도 대상인 오류가 계속 발생하면") {
            it(name = "두 번만 요청하고 마지막 예외가 발생한다.") {
                var requestCount = 0

                val exception = shouldThrow<IllegalStateException> {
                    executeWithRetry(isRetryable = { true }) {
                        requestCount++
                        throw IllegalStateException("$requestCount")
                    }
                }

                assertSoftly {
                    exception.message shouldBe "2"
                    requestCount shouldBe 2
                }
            }
        }

        context(name = "재시도 대상이 아닌 오류가 발생하면") {
            it(name = "재시도하지 않고 예외가 발생한다.") {
                var requestCount = 0

                shouldThrow<IllegalStateException> {
                    executeWithRetry(isRetryable = { false }) {
                        requestCount++
                        throw IllegalStateException()
                    }
                }

                requestCount shouldBe 1
            }
        }
    }
})
