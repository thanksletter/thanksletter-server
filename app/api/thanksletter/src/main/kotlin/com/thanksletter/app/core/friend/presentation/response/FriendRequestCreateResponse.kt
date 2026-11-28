package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.application.dto.FriendRequestResult

class FriendRequestCreateResponse(
    val result: FriendRequestResult
) {

    companion object {
        fun from(result: FriendRequestResult): FriendRequestCreateResponse {
            return FriendRequestCreateResponse(result = result)
        }
    }
}
