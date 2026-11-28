package com.thanksletter.app.core.friend.presentation.response

class FriendInvitationResponse(
    val token: String
) {

    companion object {
        fun from(token: String): FriendInvitationResponse {
            return FriendInvitationResponse(token = token)
        }
    }
}
