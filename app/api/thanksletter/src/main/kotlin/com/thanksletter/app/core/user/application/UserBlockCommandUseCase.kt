package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface UserBlockCommandUseCase {
    fun blockUser(
        tlUser: ThanksLetterUser,
        command: UserBlockCreateCommand
    )

    fun unblockUserByBlockedUserSeq(
        tlUser: ThanksLetterUser,
        blockedUserSeq: Long
    )
}
