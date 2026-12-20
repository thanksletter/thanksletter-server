package com.thanksletter.domain.rollingpaper

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class RollingPaperJoinLockPolicyUnitTest : DescribeSpec(body = {
    val now = Instant.parse("2026-12-19T12:00:00Z")

    describe(name = "함께 쓰기 참여 잠금 해제 시각 계산") {
        context(name = "12시 정각에 잠겼으면") {
            it(name = "30분 뒤인 12시 30분이다.") {
                val lockedUntil = RollingPaperJoinLockPolicy.calculateLockedUntil(now = now)

                lockedUntil shouldBe Instant.parse("2026-12-19T12:30:00Z")
            }
        }
    }

    describe(name = "함께 쓰기 참여 잠금 여부 판단") {
        val lockedUntil = Instant.parse("2026-12-19T12:30:00Z")

        context(name = "잠금 해제 시각이 없으면") {
            it(name = "잠기지 않았다.") {
                val locked = RollingPaperJoinLockPolicy.isLocked(
                    lockedUntil = null,
                    now = now
                )

                locked shouldBe false
            }
        }

        context(name = "잠금 해제 시각 1초 전이면") {
            it(name = "잠겨 있다.") {
                val locked = RollingPaperJoinLockPolicy.isLocked(
                    lockedUntil = lockedUntil,
                    now = lockedUntil.minusSeconds(1)
                )

                locked shouldBe true
            }
        }

        context(name = "잠금 해제 시각 정각이면") {
            it(name = "잠기지 않았다.") {
                val locked = RollingPaperJoinLockPolicy.isLocked(
                    lockedUntil = lockedUntil,
                    now = lockedUntil
                )

                locked shouldBe false
            }
        }
    }

    describe(name = "함께 쓰기 참여 잠금 정책 상수") {
        it(name = "3번 틀리면 30분 동안 잠근다.") {
            RollingPaperJoinLockPolicy.MAX_FAILED_ATTEMPTS shouldBe 3
            RollingPaperJoinLockPolicy.LOCK_DURATION.toMinutes() shouldBe 30
        }
    }
})
