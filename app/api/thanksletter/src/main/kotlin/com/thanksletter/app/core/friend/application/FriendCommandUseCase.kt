package com.thanksletter.app.core.friend.application

import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface FriendCommandUseCase {
    fun deleteFriend(
        tlUser: ThanksLetterUser,
        command: FriendDeleteCommand
    )
}
