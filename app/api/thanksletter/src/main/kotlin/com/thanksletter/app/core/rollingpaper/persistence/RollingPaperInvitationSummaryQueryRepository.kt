package com.thanksletter.app.core.rollingpaper.persistence

import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto

interface RollingPaperInvitationSummaryQueryRepository {
    fun findPendingByInviteeUserSeqAndCursor(
        inviteeUserSeq: Long,
        index: Long?,
        size: Int
    ): List<RollingPaperInvitationSummaryDto>

    fun findPendingInviteeUserSeqsByRollingPaperSeq(rollingPaperSeq: Long): List<Long>
}
