package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.command.ProfileImageUpdateCommand
import com.thanksletter.app.core.user.application.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.command.UserCreateCommand
import com.thanksletter.app.core.user.application.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.app.core.user.application.command.UserNicknameUpdateCommand
import com.thanksletter.app.core.user.application.command.UserNotificationUpdateCommand
import com.thanksletter.app.core.user.application.command.UserPaperGuideUpdateCommand
import com.thanksletter.app.core.user.application.command.UserStatusMessageUpdateCommand
import com.thanksletter.app.core.user.application.command.UserTermsAgreementCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface UserCommandUseCase {
    fun createUserIfAbsent(command: UserCreateCommand): Long

    fun updateSocialProfile(command: SocialProfileUpdateCommand)

    fun replaceRandomNickname(
        userSeq: Long,
        nickname: String
    )

    fun updateFriendListVisibility(
        tlUser: ThanksLetterUser,
        command: UserFriendListVisibilityUpdateCommand
    )

    fun updateInvitationAutoFriend(
        tlUser: ThanksLetterUser,
        command: UserInvitationAutoFriendUpdateCommand
    )

    fun updateNotification(
        tlUser: ThanksLetterUser,
        command: UserNotificationUpdateCommand
    )

    fun updatePaperGuide(
        tlUser: ThanksLetterUser,
        command: UserPaperGuideUpdateCommand
    )

    fun updateNickname(
        tlUser: ThanksLetterUser,
        command: UserNicknameUpdateCommand
    )

    fun updateStatusMessage(
        tlUser: ThanksLetterUser,
        command: UserStatusMessageUpdateCommand
    )

    fun updateProfileImage(
        tlUser: ThanksLetterUser,
        command: ProfileImageUpdateCommand
    )

    fun deleteProfileImage(tlUser: ThanksLetterUser)

    fun agreeTerms(
        tlUser: ThanksLetterUser,
        command: UserTermsAgreementCreateCommand
    )

    fun cancelSignUp(tlUser: ThanksLetterUser)

    fun withdrawUser(tlUser: ThanksLetterUser)
}
