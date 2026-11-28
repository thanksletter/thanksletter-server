package com.thanksletter.app.core.friend.persistence

import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto

interface FriendRequestSummaryQueryRepository {
    fun findPendingByReceiverUserSeqAndCursor(
        receiverUserSeq: Long,
        index: Long?,
        size: Int
    ): List<FriendRequestSummaryDto>

    fun findPendingByRequesterUserSeqAndCursor(
        requesterUserSeq: Long,
        index: Long?,
        size: Int
    ): List<FriendRequestSummaryDto>
}
