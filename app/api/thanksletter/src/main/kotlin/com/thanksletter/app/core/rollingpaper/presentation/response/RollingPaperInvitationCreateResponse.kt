package com.thanksletter.app.core.rollingpaper.presentation.response

class RollingPaperInvitationCreateResponse(
    val invitationSeq: Long
) {

    companion object {
        fun from(invitationSeq: Long): RollingPaperInvitationCreateResponse {
            return RollingPaperInvitationCreateResponse(invitationSeq = invitationSeq)
        }
    }
}
