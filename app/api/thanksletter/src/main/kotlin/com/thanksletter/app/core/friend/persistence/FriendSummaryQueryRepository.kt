package com.thanksletter.app.core.friend.persistence

import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto

interface FriendSummaryQueryRepository {
    fun findActiveBySourceAndCursor(
        source: Long,
        cursor: Long?,
        size: Int
    ): List<FriendSummaryDto>
}
