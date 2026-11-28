package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity

interface FriendRequestQueryRepository {
    fun findByRequesterUserSeqAndReceiverUserSeq(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ): FriendRequestJpaEntity?
}
