package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.application.dto.FriendSummariesDto

class FriendSummariesResponse(
    val friends: List<FriendSummaryResponse>,
    val nextCursor: Long?
) {

    companion object {
        fun from(friendSummaries: FriendSummariesDto): FriendSummariesResponse {
            return FriendSummariesResponse(
                friends = friendSummaries.friends.map { FriendSummaryResponse.from(friend = it) },
                nextCursor = friendSummaries.nextCursor
            )
        }
    }
}
