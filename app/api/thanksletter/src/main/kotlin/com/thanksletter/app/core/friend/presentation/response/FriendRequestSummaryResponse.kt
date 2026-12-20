package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto

class FriendRequestSummaryResponse(
    val friendRequestSeq: Long,
    val userSeq: Long,
    val nickname: String,
    val profileImageUrl: String?
) {

    companion object {
        fun of(
            friendRequest: FriendRequestSummaryDto,
            profileImageUrl: String?
        ): FriendRequestSummaryResponse {
            return FriendRequestSummaryResponse(
                friendRequestSeq = friendRequest.friendRequestSeq,
                userSeq = friendRequest.userSeq,
                nickname = friendRequest.nickname,
                profileImageUrl = profileImageUrl
            )
        }
    }
}
