package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto

class FriendRequestSummaryResponse(
    val friendRequestSeq: Long,
    val userSeq: Long,
    val nickname: String?
) {

    companion object {
        fun from(friendRequest: FriendRequestSummaryDto): FriendRequestSummaryResponse {
            return FriendRequestSummaryResponse(
                friendRequestSeq = friendRequest.friendRequestSeq,
                userSeq = friendRequest.userSeq,
                nickname = friendRequest.nickname
            )
        }
    }
}
