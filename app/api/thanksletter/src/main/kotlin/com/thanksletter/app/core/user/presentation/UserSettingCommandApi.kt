package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/users/settings"])
class UserSettingCommandApi(
    private val userCommandService: UserCommandUseCase,
    private val validator: UserClientValidator
) {

    @PutMapping(path = ["/friend-list-visibility"])
    fun updateFriendListVisibility(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserFriendListVisibilityUpdateRequest
    ): ApiResponse<Unit> {
        validator.validateUserFriendListVisibilityUpdateRequest(request = request)
        val command = UserFriendListVisibilityUpdateCommand(friendListPublic = request.friendListPublic!!)
        userCommandService.updateFriendListVisibility(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/invitation-auto-friend"])
    fun updateInvitationAutoFriend(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserInvitationAutoFriendUpdateRequest
    ): ApiResponse<Unit> {
        validator.validateUserInvitationAutoFriendUpdateRequest(request = request)
        val command = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = request.invitationAutoFriend!!)
        userCommandService.updateInvitationAutoFriend(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
