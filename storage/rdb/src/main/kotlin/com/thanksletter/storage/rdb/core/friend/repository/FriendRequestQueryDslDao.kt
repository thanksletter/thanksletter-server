package com.thanksletter.storage.rdb.core.friend.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import com.thanksletter.storage.rdb.core.friend.entity.QFriendRequestJpaEntity.friendRequestJpaEntity as fr
import org.springframework.stereotype.Repository

@Repository
internal class FriendRequestQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : FriendRequestQueryRepository {

    override fun findActiveByFriendRequestSeq(friendRequestSeq: Long): FriendRequestJpaEntity? {
        val friendRequest = queryFactory.selectFrom(fr)
            .where(
                fr.seq.eq(friendRequestSeq),
                fr._deleted.isFalse
            )
            .fetchOne()
        return friendRequest
    }

    override fun findByRequesterUserSeqAndReceiverUserSeq(
        requesterUserSeq: Long,
        receiverUserSeq: Long
    ): FriendRequestJpaEntity? {
        val friendRequest = queryFactory.selectFrom(fr)
            .where(
                fr.requesterUserSeq.eq(requesterUserSeq),
                fr.receiverUserSeq.eq(receiverUserSeq)
            )
            .fetchOne()
        return friendRequest
    }
}
