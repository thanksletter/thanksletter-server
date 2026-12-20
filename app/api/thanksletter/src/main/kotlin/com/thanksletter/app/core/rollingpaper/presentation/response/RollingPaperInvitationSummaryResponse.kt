package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto

class RollingPaperInvitationSummaryResponse(
    val invitationSeq: Long,
    val rollingPaperId: String,
    val title: String,
    val inviterUserSeq: Long,
    val inviterNickname: String,
    val memberCount: Long
) {

    companion object {
        fun from(invitation: RollingPaperInvitationSummaryDto): RollingPaperInvitationSummaryResponse {
            return RollingPaperInvitationSummaryResponse(
                invitationSeq = invitation.invitationSeq,
                rollingPaperId = invitation.rollingPaperId,
                title = invitation.title,
                inviterUserSeq = invitation.inviterUserSeq,
                inviterNickname = invitation.inviterNickname,
                memberCount = invitation.memberCount
            )
        }
    }
}
