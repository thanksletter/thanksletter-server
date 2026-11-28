package com.thanksletter.app.core.friend.application.dto

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto

data class FriendSummariesDto(
    val friends: List<FriendSummaryDto>,
    val nextCursor: Long?
) {

    companion object {
        fun of(
            friends: List<FriendSummaryDto>,
            size: Int
        ): FriendSummariesDto {
            val hasNext = friends.size > size
            val pageFriends = friends.take(n = size)
            val nextCursor = if (hasNext) pageFriends.last().friendSeq else null
            return FriendSummariesDto(
                friends = pageFriends,
                nextCursor = nextCursor
            )
        }
    }
}
