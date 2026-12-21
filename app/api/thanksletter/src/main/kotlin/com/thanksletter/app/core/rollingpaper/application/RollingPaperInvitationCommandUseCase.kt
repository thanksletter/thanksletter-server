package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperInvitationCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface RollingPaperInvitationCommandUseCase {
    fun createRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long?,
        command: RollingPaperInvitationCreateCommand
    ): Long

    fun acceptRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    )

    fun declineRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        invitationSeq: Long
    )

    fun findRollingPaperInvitationSeqByRollingPaperIdAndInviteeUserSeq(
        rollingPaperId: String,
        inviteeUserSeq: Long
    ): Long?

    fun findRollingPaperInvitationSeqByShareTokenAndInviteeUserSeq(
        shareToken: String,
        inviteeUserSeq: Long
    ): Long?

    fun cancelRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        invitationSeq: Long?
    )
}
