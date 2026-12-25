package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.application.dto.command.FriendInvitationDto

class FriendInvitationResponse(
    val token: String,
    val shortUrl: String
) {

    companion object {
        fun from(friendInvitation: FriendInvitationDto): FriendInvitationResponse {
            return FriendInvitationResponse(
                token = friendInvitation.token,
                shortUrl = friendInvitation.shortUrl
            )
        }
    }
}
