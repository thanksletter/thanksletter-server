package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto

class FriendSummaryResponse(
    val userSeq: Long,
    val nickname: String?
) {

    companion object {
        fun from(friend: FriendSummaryDto): FriendSummaryResponse {
            return FriendSummaryResponse(
                userSeq = friend.userSeq,
                nickname = friend.nickname
            )
        }
    }
}
