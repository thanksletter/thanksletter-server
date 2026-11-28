package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import java.time.LocalDateTime

class FriendSummaryResponse(
    val friendUserSeq: Long,
    val nickname: String?,
    val friendedAt: LocalDateTime
) {

    companion object {
        fun from(friend: FriendSummaryDto): FriendSummaryResponse {
            return FriendSummaryResponse(
                friendUserSeq = friend.friendUserSeq,
                nickname = friend.nickname,
                friendedAt = friend.friendedAt
            )
        }
    }
}
