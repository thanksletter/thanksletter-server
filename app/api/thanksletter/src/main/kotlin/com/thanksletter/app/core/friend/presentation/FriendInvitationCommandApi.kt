package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.dto.command.FriendInvitationAcceptCommand
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.friend.presentation.response.FriendInvitationResponse
import com.thanksletter.app.core.friend.presentation.response.FriendRequestCreateResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/friends/invitations"])
class FriendInvitationCommandApi(
    private val friendFacade: FriendFacade,
    private val validator: FriendClientValidator
) {

    @PostMapping
    fun issueFriendInvitation(@LoginOnly thanksLetterUser: ThanksLetterUser): ApiResponse<FriendInvitationResponse> {
        val friendInvitation = friendFacade.issueFriendInvitation(tlUser = thanksLetterUser)
        val payload = FriendInvitationResponse.from(friendInvitation = friendInvitation)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @PostMapping(path = ["/{token}/accept"])
    fun acceptFriendInvitation(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable token: String
    ): ApiResponse<FriendRequestCreateResponse> {
        validator.validateFriendInvitationToken(token = token)
        val command = FriendInvitationAcceptCommand(
            token = token,
            requestedAt = Instant.now()
        )
        val result = friendFacade.acceptFriendInvitation(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = FriendRequestCreateResponse.from(result = result)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
