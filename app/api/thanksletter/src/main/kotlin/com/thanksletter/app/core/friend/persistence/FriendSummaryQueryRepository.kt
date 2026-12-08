package com.thanksletter.app.core.friend.persistence

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto

interface FriendSummaryQueryRepository {
    fun findActiveBySourceAndCursor(
        source: Long,
        index: Long?,
        size: Int
    ): List<FriendSummaryDto>

    fun findActiveExceptBlockedBySourceAndCursor(
        source: Long,
        index: Long?,
        size: Int
    ): List<FriendSummaryDto>
}
