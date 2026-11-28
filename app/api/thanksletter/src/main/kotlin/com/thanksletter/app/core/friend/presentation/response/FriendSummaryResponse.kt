package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto

class FriendSummaryResponse(
    val friendSeq: Long,
    val userSeq: Long,
    val nickname: String
) {

    companion object {
        fun from(friend: FriendSummaryDto): FriendSummaryResponse {
            return FriendSummaryResponse(
                friendSeq = friend.friendSeq,
                userSeq = friend.userSeq,
                nickname = friend.nickname
            )
        }
    }
}
