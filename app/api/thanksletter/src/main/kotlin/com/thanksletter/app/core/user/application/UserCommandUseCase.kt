package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.command.UserCreateCommand
import com.thanksletter.app.core.user.application.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface UserCommandUseCase {
    fun createUserIfAbsent(command: UserCreateCommand): Long

    fun updateSocialProfile(command: SocialProfileUpdateCommand)

    fun updateFriendListVisibility(
        tlUser: ThanksLetterUser,
        command: UserFriendListVisibilityUpdateCommand
    )

    fun updateInvitationAutoFriend(
        tlUser: ThanksLetterUser,
        command: UserInvitationAutoFriendUpdateCommand
    )

    fun withdrawUser(tlUser: ThanksLetterUser)
}
