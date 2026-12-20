package com.thanksletter.app.core.user.presentation.response

import com.thanksletter.app.core.user.persistence.dto.UserStatsDto

class UserStatsResponse(
    val receivedNoteCount: Long,
    val sentNoteCount: Long,
    val friendCount: Long,
    val postItCount: Long,
    val rollingPaperCount: Long
) {

    companion object {
        fun from(userStats: UserStatsDto): UserStatsResponse {
            return UserStatsResponse(
                receivedNoteCount = userStats.receivedNoteCount,
                sentNoteCount = userStats.sentNoteCount,
                friendCount = userStats.friendCount,
                postItCount = userStats.postItCount,
                rollingPaperCount = userStats.rollingPaperCount
            )
        }
    }
}
