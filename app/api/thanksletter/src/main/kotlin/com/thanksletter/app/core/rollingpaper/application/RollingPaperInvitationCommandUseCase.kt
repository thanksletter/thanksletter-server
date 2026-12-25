package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperInvitationCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface RollingPaperInvitationCommandUseCase {
    fun createRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        command: RollingPaperInvitationCreateCommand
    ): Long

    fun acceptRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        invitationSeq: Long
    )

    fun declineRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        invitationSeq: Long
    )

    fun findRollingPaperIdByInvitationSeq(invitationSeq: Long): String

    fun cancelRollingPaperInvitation(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        inviteeUserSeq: Long
    )
}
