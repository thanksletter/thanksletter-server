package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.OPEN
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.CREAM
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.PLAIN
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.RESTORABLE_DURATION
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC

class RollingPaperJpaEntityUnitTest : DescribeSpec(body = {
    val ownerUserSeq = 1L
    val otherUserSeq = 2L
    val deletedAt = Instant.parse("2026-11-30T12:00:00Z")

    fun createRollingPaper(linkStatus: RollingPaperLinkStatus): RollingPaperJpaEntity {
        return RollingPaperJpaEntity(
            rollingPaperId = "abcde12345",
            userSeq = ownerUserSeq,
            paperType = PERSONAL,
            _title = "제목",
            _description = null,
            _backgroundColor = CREAM,
            _backgroundPattern = PLAIN,
            _shareToken = "shareToken",
            _linkStatus = linkStatus,
            passwordHash = null
        )
    }

    describe(name = "공유 링크 공개 중지 확인") {
        context(name = "공개를 중지한 롤링 페이퍼를 주인이 아닌 사용자가 확인하면") {
            it(name = "공개 중지로 판단한다.") {
                val rollingPaper = createRollingPaper(linkStatus = CLOSED)

                val closed = rollingPaper.isClosedTo(userSeq = otherUserSeq)

                closed shouldBe true
            }
        }

        context(name = "공개를 중지한 롤링 페이퍼를 주인이 확인하면") {
            it(name = "주인에게는 공개 중지를 적용하지 않는다.") {
                val rollingPaper = createRollingPaper(linkStatus = CLOSED)

                val closed = rollingPaper.isClosedTo(userSeq = ownerUserSeq)

                closed shouldBe false
            }
        }

        context(name = "공개 중인 롤링 페이퍼면") {
            it(name = "공개 중지로 판단하지 않는다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)

                val closed = rollingPaper.isClosedTo(userSeq = otherUserSeq)

                closed shouldBe false
            }
        }
    }

    describe(name = "롤링 페이퍼 복구 시간 확인") {
        context(name = "삭제한 지 5초가 지났으면") {
            it(name = "복구할 수 있다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)
                rollingPaper.updateDeletedStatus(
                    deleted = true,
                    deletedAt = deletedAt
                )

                val restorable = rollingPaper.isRestorableAt(restoredAt = deletedAt.plusSeconds(5))

                restorable shouldBe true
            }
        }

        context(name = "삭제한 지 10초가 되는 시각이면") {
            it(name = "복구할 수 있다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)
                rollingPaper.updateDeletedStatus(
                    deleted = true,
                    deletedAt = deletedAt
                )

                val restorable = rollingPaper.isRestorableAt(restoredAt = deletedAt.plus(RESTORABLE_DURATION))

                restorable shouldBe true
            }
        }

        context(name = "삭제한 지 10초에서 1마이크로초 미만으로 지났으면") {
            it(name = "복구할 수 있다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)
                rollingPaper.updateDeletedStatus(
                    deleted = true,
                    deletedAt = deletedAt
                )

                val restorable = rollingPaper.isRestorableAt(restoredAt = deletedAt.plus(RESTORABLE_DURATION).plusNanos(999))

                restorable shouldBe true
            }
        }

        context(name = "삭제한 지 10초에서 1마이크로초가 지났으면") {
            it(name = "복구할 수 없다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)
                rollingPaper.updateDeletedStatus(
                    deleted = true,
                    deletedAt = deletedAt
                )

                val restorable = rollingPaper.isRestorableAt(restoredAt = deletedAt.plus(RESTORABLE_DURATION).plusNanos(1_000))

                restorable shouldBe false
            }
        }

        context(name = "삭제 시각이 없으면") {
            it(name = "복구할 수 없다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)

                val restorable = rollingPaper.isRestorableAt(restoredAt = deletedAt)

                restorable shouldBe false
            }
        }
    }

    describe(name = "롤링 페이퍼 삭제 상태 변경") {
        context(name = "나노초가 포함된 시각으로 삭제하면") {
            it(name = "삭제 시각을 마이크로초까지만 저장한다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)

                rollingPaper.updateDeletedStatus(
                    deleted = true,
                    deletedAt = deletedAt.plusNanos(1_999)
                )

                rollingPaper.deletedAt shouldBe LocalDateTime.ofInstant(deletedAt.plusNanos(1_000), UTC)
            }
        }

        context(name = "삭제를 취소하면") {
            it(name = "삭제 시각을 초기화한다.") {
                val rollingPaper = createRollingPaper(linkStatus = OPEN)
                rollingPaper.updateDeletedStatus(
                    deleted = true,
                    deletedAt = deletedAt
                )

                rollingPaper.updateDeletedStatus(
                    deleted = false,
                    deletedAt = null
                )

                rollingPaper.deletedAt shouldBe null
            }
        }
    }
})
