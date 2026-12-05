package com.thanksletter.storage.rdb.core.rollingpaper.entity

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class RollingPaperMemberJpaEntityUnitTest : DescribeSpec(body = {
    describe(name = "롤링 페이퍼 멤버 나가기") {
        context(name = "멤버가 나가면") {
            it(name = "삭제 상태로 변경한다.") {
                val member = RollingPaperMemberJpaEntity(
                    rollingPaperSeq = 10L,
                    userSeq = 1L
                )

                member.leave()

                member.deleted shouldBe true
            }
        }
    }
})
