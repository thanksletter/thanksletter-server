package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface RollingPaperInvitationQueryUseCase {
    fun findReceivedRollingPaperInvitationSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<RollingPaperInvitationSummaryDto>

    fun findPendingRollingPaperInviteeUserSeqs(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): List<Long>
}
