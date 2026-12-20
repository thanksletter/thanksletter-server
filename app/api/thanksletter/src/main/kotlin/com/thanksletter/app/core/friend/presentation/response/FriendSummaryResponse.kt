package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto

class FriendSummaryResponse(
    val friendSeq: Long,
    val userSeq: Long,
    val nickname: String,
    val profileImageUrl: String?
) {

    companion object {
        fun of(
            friend: FriendSummaryDto,
            profileImageUrl: String?
        ): FriendSummaryResponse {
            return FriendSummaryResponse(
                friendSeq = friend.friendSeq,
                userSeq = friend.userSeq,
                nickname = friend.nickname,
                profileImageUrl = profileImageUrl
            )
        }
    }
}
