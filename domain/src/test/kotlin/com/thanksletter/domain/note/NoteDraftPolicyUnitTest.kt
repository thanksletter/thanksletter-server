package com.thanksletter.domain.note

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class NoteDraftPolicyUnitTest : DescribeSpec(body = {
    describe(name = "임시 저장 개수 제한 확인") {
        context(name = "저장한 임시 저장이 19개이면") {
            it(name = "새로 저장할 수 있다.") {
                NoteDraftPolicy.isSaveLimitReached(savedCount = 19) shouldBe false
            }
        }

        context(name = "저장한 임시 저장이 20개이면") {
            it(name = "새로 저장할 수 없다.") {
                NoteDraftPolicy.isSaveLimitReached(savedCount = 20) shouldBe true
            }
        }
    }
})
