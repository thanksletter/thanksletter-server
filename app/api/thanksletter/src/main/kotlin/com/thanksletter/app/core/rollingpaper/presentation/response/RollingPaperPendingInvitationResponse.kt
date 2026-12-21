package com.thanksletter.app.core.rollingpaper.presentation.response

data class RollingPaperPendingInvitationResponse(
    val inviteeUserSeq: Long
) {
    companion object {
        fun from(inviteeUserSeq: Long): RollingPaperPendingInvitationResponse {
            return RollingPaperPendingInvitationResponse(inviteeUserSeq = inviteeUserSeq)
        }
    }
}
