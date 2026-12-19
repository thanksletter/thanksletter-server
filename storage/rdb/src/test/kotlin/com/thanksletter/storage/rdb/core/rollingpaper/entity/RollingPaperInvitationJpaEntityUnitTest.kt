package com.thanksletter.storage.rdb.core.rollingpaper.entity

import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.CANCELED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.DECLINED
import com.thanksletter.domain.rollingpaper.RollingPaperInvitationStatus.PENDING
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class RollingPaperInvitationJpaEntityUnitTest : DescribeSpec(body = {
    val inviterUserSeq = 1L
    val newInviterUserSeq = 2L

    fun createInvitation(status: RollingPaperInvitationStatus): RollingPaperInvitationJpaEntity {
        return RollingPaperInvitationJpaEntity(
            rollingPaperSeq = 10L,
            _inviterUserSeq = inviterUserSeq,
            inviteeUserSeq = 3L,
            _status = status
        )
    }

    describe(name = "그룹 초대 대기 확인") {
        context(name = "대기 중인 초대면") {
            it(name = "대기 중으로 판단한다.") {
                val invitation = createInvitation(status = PENDING)

                val pending = invitation.isPending()

                pending shouldBe true
            }
        }

        context(name = "거절한 초대면") {
            it(name = "대기 중으로 판단하지 않는다.") {
                val invitation = createInvitation(status = DECLINED)

                val pending = invitation.isPending()

                pending shouldBe false
            }
        }
    }

    describe(name = "그룹 초대 취소") {
        context(name = "대기 중인 초대를 취소하면") {
            it(name = "취소 상태로 변경한다.") {
                val invitation = createInvitation(status = PENDING)

                invitation.cancel()

                invitation.status shouldBe CANCELED
            }
        }
    }

    describe(name = "초대한 사용자 확인") {
        context(name = "초대한 사용자면") {
            it(name = "초대한 사용자로 판단한다.") {
                val invitation = createInvitation(status = PENDING)

                val inviter = invitation.isInviter(userSeq = inviterUserSeq)

                inviter shouldBe true
            }
        }

        context(name = "초대한 사용자가 아니면") {
            it(name = "초대한 사용자로 판단하지 않는다.") {
                val invitation = createInvitation(status = PENDING)

                val inviter = invitation.isInviter(userSeq = newInviterUserSeq)

                inviter shouldBe false
            }
        }
    }

    describe(name = "그룹 다시 초대") {
        context(name = "취소한 초대를 다른 멤버가 다시 초대하면") {
            it(name = "초대한 사용자를 다시 초대한 멤버로 변경한다.") {
                val invitation = createInvitation(status = CANCELED)

                invitation.reinvite(inviterUserSeq = newInviterUserSeq)

                invitation.inviterUserSeq shouldBe newInviterUserSeq
            }

            it(name = "대기 상태로 변경한다.") {
                val invitation = createInvitation(status = CANCELED)

                invitation.reinvite(inviterUserSeq = newInviterUserSeq)

                invitation.status shouldBe PENDING
            }
        }
    }
})
