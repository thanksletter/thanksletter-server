package com.thanksletter.storage.rdb.core.rollingpaper.entity

import io.kotest.assertions.assertSoftly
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

            it(name = "내보낸 상태로 변경하지 않는다.") {
                val member = RollingPaperMemberJpaEntity(
                    rollingPaperSeq = 10L,
                    userSeq = 1L
                )

                member.leave()

                member.removedByOwner shouldBe false
            }
        }
    }

    describe(name = "롤링 페이퍼 멤버 내보내기") {
        context(name = "멤버를 내보내면") {
            it(name = "삭제 상태와 내보낸 상태로 변경한다.") {
                val member = RollingPaperMemberJpaEntity(
                    rollingPaperSeq = 10L,
                    userSeq = 1L
                )

                member.removeByOwner()

                assertSoftly {
                    member.deleted shouldBe true
                    member.removedByOwner shouldBe true
                }
            }
        }
    }

    describe(name = "롤링 페이퍼 멤버 재참여") {
        context(name = "내보낸 멤버가 다시 참여하면") {
            it(name = "삭제 상태와 내보낸 상태를 해제한다.") {
                val member = RollingPaperMemberJpaEntity(
                    rollingPaperSeq = 10L,
                    userSeq = 1L
                )
                member.removeByOwner()

                member.rejoin()

                assertSoftly {
                    member.deleted shouldBe false
                    member.removedByOwner shouldBe false
                }
            }
        }
    }
})
