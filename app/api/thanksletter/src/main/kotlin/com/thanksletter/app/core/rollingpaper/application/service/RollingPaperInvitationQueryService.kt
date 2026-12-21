package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.validator.RollingPaperValidator
import com.thanksletter.app.core.rollingpaper.persistence.RollingPaperInvitationSummaryQueryRepository
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperInvitationQueryService(
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperInvitationSummaryQueryRepository: RollingPaperInvitationSummaryQueryRepository,
    private val validator: RollingPaperValidator
) : RollingPaperInvitationQueryUseCase {

    companion object {
        private const val PENDING_INVITATION_FORBIDDEN_MESSAGE = "롤링 페이퍼 초대 목록을 조회할 권한이 없습니다."
    }

    @Transactional(readOnly = true)
    override fun findReceivedRollingPaperInvitationSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<RollingPaperInvitationSummaryDto> {
        return rollingPaperInvitationSummaryQueryRepository.findPendingByInviteeUserSeqAndCursor(
            inviteeUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun findPendingRollingPaperInviteeUserSeqs(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): List<Long> {
        val rollingPaper = rollingPaperQueryService.findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateMember(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = PENDING_INVITATION_FORBIDDEN_MESSAGE
        )
        return rollingPaperInvitationSummaryQueryRepository.findPendingInviteeUserSeqsByRollingPaperSeq(
            rollingPaperSeq = rollingPaper.seq!!
        )
    }
}
