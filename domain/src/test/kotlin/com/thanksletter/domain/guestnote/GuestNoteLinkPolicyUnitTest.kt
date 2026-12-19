package com.thanksletter.domain.guestnote

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Instant

class GuestNoteLinkPolicyUnitTest : DescribeSpec(body = {
    describe(name = "비회원 쪽지 링크 만료 시각 계산") {
        context(name = "2026년 12월 1일 12시에 보냈으면") {
            it(name = "30일 뒤인 12월 31일 12시다.") {
                val expiresAt = GuestNoteLinkPolicy.calculateExpiresAt(now = Instant.parse("2026-12-01T12:00:00Z"))

                expiresAt shouldBe Instant.parse("2026-12-31T12:00:00Z")
            }
        }
    }
})
