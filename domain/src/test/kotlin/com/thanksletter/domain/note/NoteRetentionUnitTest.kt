package com.thanksletter.domain.note

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class NoteRetentionUnitTest : DescribeSpec(body = {
    describe(name = "휴지통 쪽지 영구 삭제 예정 시각 계산") {
        context(name = "2026년 12월 1일 12시에 휴지통으로 옮겼으면") {
            it(name = "30일 뒤인 12월 31일 12시다.") {
                val expiresAt = NoteRetention.calculateTrashExpiresAt(trashedAt = Instant.parse("2026-12-01T12:00:00Z"))

                expiresAt shouldBe Instant.parse("2026-12-31T12:00:00Z")
            }
        }
    }

    describe(name = "휴지통 쪽지 만료 기준 시각 계산") {
        context(name = "지금이 2026년 12월 31일 12시이면") {
            it(name = "30일 전인 12월 1일 12시다.") {
                val expiredBefore = NoteRetention.calculateTrashExpiredBefore(now = Instant.parse("2026-12-31T12:00:00Z"))

                expiredBefore shouldBe Instant.parse("2026-12-01T12:00:00Z")
            }
        }
    }

    describe(name = "보관 기간이 지난 기준 시각 계산") {
        val now = Instant.parse("2026-12-06T19:00:00Z")

        context(name = "휴지통은") {
            it(name = "30일 전 시각이다.") {
                NoteRetention.calculateTrashExpiredBefore(now = now) shouldBe Instant.parse("2026-11-06T19:00:00Z")
            }
        }

        context(name = "임시 저장은") {
            it(name = "90일 전 시각이다.") {
                NoteRetention.calculateDraftExpiredBefore(now = now) shouldBe Instant.parse("2026-09-07T19:00:00Z")
            }
        }

        context(name = "보낸 쪽지는 2028년 2월 29일 기준이면") {
            it(name = "3년 전 2월 28일 같은 시각이다.") {
                val sentExpiredBefore = NoteRetention.calculateSentExpiredBefore(now = Instant.parse("2028-02-29T19:00:00Z"))

                sentExpiredBefore shouldBe Instant.parse("2025-02-28T19:00:00Z")
            }
        }
    }
})
