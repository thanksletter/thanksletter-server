package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface UserCommandUseCase {
    fun updateFriendListVisibility(
        tlUser: ThanksLetterUser,
        command: UserFriendListVisibilityUpdateCommand
    )

    fun updateInvitationAutoFriend(
        tlUser: ThanksLetterUser,
        command: UserInvitationAutoFriendUpdateCommand
    )
}
