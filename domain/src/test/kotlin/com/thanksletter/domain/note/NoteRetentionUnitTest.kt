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
})
