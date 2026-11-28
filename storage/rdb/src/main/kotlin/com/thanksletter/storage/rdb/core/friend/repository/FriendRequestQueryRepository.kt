package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity

interface FriendRequestQueryRepository {
    fun findActiveByFriendRequestSeq(friendRequestSeq: Long): FriendRequestJpaEntity?

    fun findByRequesterUserSeqAndReceiverUserSeq(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ): FriendRequestJpaEntity?
}
