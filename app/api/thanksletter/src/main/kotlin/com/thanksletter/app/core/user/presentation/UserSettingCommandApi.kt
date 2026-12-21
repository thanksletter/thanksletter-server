package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.app.core.user.presentation.request.ProfileImageUpdateRequest
import com.thanksletter.app.core.user.presentation.request.ProfileImageUploadRequest
import com.thanksletter.app.core.user.presentation.request.UserFriendListVisibilityUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserInvitationAutoFriendUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNicknameUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserNotificationUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserPaperGuideUpdateRequest
import com.thanksletter.app.core.user.presentation.request.UserStatusMessageUpdateRequest
import com.thanksletter.app.core.user.presentation.response.ProfileImageUploadResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/users/settings"])
class UserSettingCommandApi(
    private val userCommandService: UserCommandUseCase,
    private val userProfileImageFacade: UserProfileImageFacade,
    private val validator: UserClientValidator
) {

    @PutMapping(path = ["/friend-list-visibility"])
    fun updateFriendListVisibility(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserFriendListVisibilityUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateUserFriendListVisibilityUpdateRequest(request = request)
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
        val command = validator.validateUserInvitationAutoFriendUpdateRequest(request = request)
        userCommandService.updateInvitationAutoFriend(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/notification"])
    fun updateNotification(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserNotificationUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateUserNotificationUpdateRequest(request = request)
        userCommandService.updateNotification(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/paper-guide"])
    fun updatePaperGuide(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserPaperGuideUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateUserPaperGuideUpdateRequest(request = request)
        userCommandService.updatePaperGuide(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/nickname"])
    fun updateNickname(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserNicknameUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateUserNicknameUpdateRequest(request = request)
        userCommandService.updateNickname(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/status-message"])
    fun updateStatusMessage(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserStatusMessageUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateUserStatusMessageUpdateRequest(request = request)
        userCommandService.updateStatusMessage(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/profile-image/upload-url"])
    fun issueProfileImageUpload(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: ProfileImageUploadRequest
    ): ApiResponse<ProfileImageUploadResponse> {
        val command = validator.validateProfileImageUploadRequest(request = request)
        val upload = userProfileImageFacade.issueProfileImageUpload(
            tlUser = thanksLetterUser,
            command = command,
            issuedAt = Instant.now()
        )
        val payload = ProfileImageUploadResponse.from(upload = upload)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PutMapping(path = ["/profile-image"])
    fun updateProfileImage(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: ProfileImageUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateProfileImageUpdateRequest(request = request)
        userProfileImageFacade.updateProfileImage(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/profile-image"])
    fun deleteProfileImage(@LoginOnly thanksLetterUser: ThanksLetterUser): ApiResponse<Unit> {
        userCommandService.deleteProfileImage(tlUser = thanksLetterUser)
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
