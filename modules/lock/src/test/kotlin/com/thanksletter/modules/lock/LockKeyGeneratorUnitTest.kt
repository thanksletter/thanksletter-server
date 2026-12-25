package com.thanksletter.modules.lock

import com.thanksletter.modules.lock.LockKeyGenerator.INVALID_LOCK_MESSAGE
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class LockKeyGeneratorUnitTest : DescribeSpec(body = {
    val arguments = mapOf(
        "big" to 10L,
        "small" to 2L,
        "firstText" to "abc",
        "secondText" to "abcd",
        "items" to arrayListOf(1, 2, 3),
        "empty" to null
    )

    describe(name = "락 키 생성") {
        context(name = "키를 여러 개 지정하면") {
            it(name = "적은 순서대로 이은 락 키를 응답한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    keys = arrayOf("big", "small")
                )

                val lockKey = LockKeyGenerator.generate(
                    distributedLock = distributedLock,
                    arguments = arguments
                )

                lockKey shouldBe "lock:test:10:2"
            }
        }

        context(name = "정렬을 지정하면") {
            it(name = "작은 번호부터 이은 락 키를 응답한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    keys = arrayOf("big", "small"),
                    sorted = true
                )

                val lockKey = LockKeyGenerator.generate(
                    distributedLock = distributedLock,
                    arguments = arguments
                )

                lockKey shouldBe "lock:test:2:10"
            }
        }

        context(name = "고정 키를 지정하면") {
            it(name = "인자와 관계없이 고정 키로 생성한 락 키를 응답한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    fixedKey = "all"
                )

                val lockKey = LockKeyGenerator.generate(
                    distributedLock = distributedLock,
                    arguments = arguments
                )

                lockKey shouldBe "lock:test:all"
            }
        }

        context(name = "인자가 가진 값의 이름을 지정하면") {
            it(name = "인자에서 찾은 값으로 생성한 락 키를 응답한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    keys = arrayOf("size")
                )

                val lockKey = LockKeyGenerator.generate(
                    distributedLock = distributedLock,
                    arguments = arguments
                )

                lockKey shouldBe "lock:test:3"
            }
        }
    }

    describe(name = "잘못된 락 설정") {
        context(name = "키와 고정 키를 모두 생략하면") {
            it(name = "IllegalStateException이 발생한다.") {
                val distributedLock = DistributedLock(name = "test")

                val exception = shouldThrow<IllegalStateException> {
                    LockKeyGenerator.generate(
                        distributedLock = distributedLock,
                        arguments = arguments
                    )
                }

                exception.message shouldBe INVALID_LOCK_MESSAGE
            }
        }

        context(name = "인자에 없는 이름을 지정하면") {
            it(name = "IllegalStateException이 발생한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    keys = arrayOf("unknown")
                )

                val exception = shouldThrow<IllegalStateException> {
                    LockKeyGenerator.generate(
                        distributedLock = distributedLock,
                        arguments = arguments
                    )
                }

                exception.message shouldBe INVALID_LOCK_MESSAGE
            }
        }

        context(name = "여러 인자가 가진 값의 이름을 지정하면") {
            it(name = "IllegalStateException이 발생한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    keys = arrayOf("length")
                )

                val exception = shouldThrow<IllegalStateException> {
                    LockKeyGenerator.generate(
                        distributedLock = distributedLock,
                        arguments = arguments
                    )
                }

                exception.message shouldBe INVALID_LOCK_MESSAGE
            }
        }

        context(name = "값이 null인 키를 지정하면") {
            it(name = "IllegalStateException이 발생한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    keys = arrayOf("empty")
                )

                val exception = shouldThrow<IllegalStateException> {
                    LockKeyGenerator.generate(
                        distributedLock = distributedLock,
                        arguments = arguments
                    )
                }

                exception.message shouldBe INVALID_LOCK_MESSAGE
            }
        }

        context(name = "번호가 아닌 키에 정렬을 지정하면") {
            it(name = "IllegalStateException이 발생한다.") {
                val distributedLock = DistributedLock(
                    name = "test",
                    keys = arrayOf("big", "firstText"),
                    sorted = true
                )

                val exception = shouldThrow<IllegalStateException> {
                    LockKeyGenerator.generate(
                        distributedLock = distributedLock,
                        arguments = arguments
                    )
                }

                exception.message shouldBe INVALID_LOCK_MESSAGE
            }
        }
    }
})
