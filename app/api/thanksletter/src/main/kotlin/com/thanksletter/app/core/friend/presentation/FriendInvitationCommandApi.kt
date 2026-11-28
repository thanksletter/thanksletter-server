package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.friend.presentation.response.FriendInvitationResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/friends/invitations"])
class FriendInvitationCommandApi(
    private val friendFacade: FriendFacade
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
}
