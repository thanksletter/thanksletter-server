package com.thanksletter.storage.rdb.core.friend.entity

import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity.Companion.RE_REQUEST_WAITING_DURATION
import io.kotest.assertions.assertSoftly
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC

class FriendJpaEntityUnitTest : DescribeSpec(body = {
    val deletedAt = Instant.parse("2026-11-30T12:00:00Z")

    fun createFriend(): FriendJpaEntity {
        return FriendJpaEntity(
            source = 1L,
            target = 2L
        )
    }

    describe(name = "친구 다시 요청 가능 시각 확인") {
        context(name = "친구에서 삭제한 적이 없으면") {
            it(name = "다시 요청할 수 있다.") {
                val friend = createFriend()

                val reRequestable = friend.isReRequestableAt(requestedAt = deletedAt)

                reRequestable shouldBe true
            }
        }

        context(name = "삭제한 지 30분이 되는 시각이면") {
            it(name = "다시 요청할 수 있다.") {
                val friend = createFriend()
                friend.delete(deletedAt = deletedAt)

                val reRequestable = friend.isReRequestableAt(requestedAt = deletedAt.plus(RE_REQUEST_WAITING_DURATION))

                reRequestable shouldBe true
            }
        }

        context(name = "삭제한 지 1시간이 지났으면") {
            it(name = "다시 요청할 수 있다.") {
                val friend = createFriend()
                friend.delete(deletedAt = deletedAt)

                val reRequestable = friend.isReRequestableAt(requestedAt = deletedAt.plus(Duration.ofHours(1)))

                reRequestable shouldBe true
            }
        }

        context(name = "삭제한 지 30분에서 1마이크로초가 모자라면") {
            it(name = "다시 요청할 수 없다.") {
                val friend = createFriend()
                friend.delete(deletedAt = deletedAt)

                val reRequestable = friend.isReRequestableAt(requestedAt = deletedAt.plus(RE_REQUEST_WAITING_DURATION).minusNanos(1_000))

                reRequestable shouldBe false
            }
        }
    }

    describe(name = "친구 삭제") {
        context(name = "나노초가 포함된 시각으로 삭제하면") {
            it(name = "삭제 시각을 마이크로초까지만 저장한다.") {
                val friend = createFriend()

                friend.delete(deletedAt = deletedAt.plusNanos(1_999))

                friend.deletedAt shouldBe LocalDateTime.ofInstant(deletedAt.plusNanos(1_000), UTC)
            }
        }
    }

    describe(name = "친구 복구") {
        context(name = "삭제한 친구를 복구하면") {
            it(name = "삭제 여부와 삭제 시각을 초기화한다.") {
                val friend = createFriend()
                friend.delete(deletedAt = deletedAt)

                friend.restore()

                assertSoftly {
                    friend.deleted shouldBe false
                    friend.deletedAt shouldBe null
                }
            }
        }

        context(name = "메모가 남은 채 삭제된 친구를 복구하면") {
            it(name = "메모를 초기화한다.") {
                val friend = createFriend()
                friend.delete(deletedAt = deletedAt)
                friend.updateMemo(memo = "대학 동기")

                friend.restore()

                friend.memo shouldBe null
            }
        }

        context(name = "삭제하지 않은 친구를 복구하면") {
            it(name = "메모를 유지한다.") {
                val friend = createFriend()
                friend.updateMemo(memo = "대학 동기")

                friend.restore()

                friend.memo shouldBe "대학 동기"
            }
        }
    }
})
