package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.presentation.response.FriendInvitationInviterResponse
import com.thanksletter.app.core.friend.presentation.response.FriendInvitationPreviewResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/friends/invitations"])
class FriendInvitationQueryApi(
    private val friendInvitationQueryService: FriendInvitationQueryUseCase,
    private val validator: FriendClientValidator
) {

    @GetMapping(path = ["/{token}"])
    fun findFriendInvitationInviter(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable token: String
    ): ApiResponse<FriendInvitationInviterResponse> {
        validator.validateFriendInvitationToken(token = token)
        val inviter = friendInvitationQueryService.findFriendInvitationInviter(
            tlUser = thanksLetterUser,
            token = token
        )
        val payload = FriendInvitationInviterResponse.from(inviter = inviter)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{token}/preview"])
    fun findFriendInvitationPreview(
        @PathVariable token: String
    ): ApiResponse<FriendInvitationPreviewResponse> {
        validator.validateFriendInvitationToken(token = token)
        val preview = friendInvitationQueryService.findFriendInvitationPreview(token = token)
        val payload = FriendInvitationPreviewResponse.from(preview = preview)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
