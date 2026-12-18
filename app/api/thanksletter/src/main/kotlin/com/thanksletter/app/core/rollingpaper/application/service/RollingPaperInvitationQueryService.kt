package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.persistence.RollingPaperInvitationSummaryQueryRepository
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperInvitationQueryService(
    private val rollingPaperInvitationSummaryQueryRepository: RollingPaperInvitationSummaryQueryRepository
) : RollingPaperInvitationQueryUseCase {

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
}
