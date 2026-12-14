package com.thanksletter.app.core.friend.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto
import com.thanksletter.domain.friend.FriendRequestStatus.PENDING
import com.thanksletter.storage.rdb.core.friend.entity.QFriendRequestJpaEntity.friendRequestJpaEntity as fr
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import org.springframework.stereotype.Repository

@Repository
internal class FriendRequestSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : FriendRequestSummaryQueryRepository {

    override fun findPendingByReceiverUserSeqAndCursor(
        receiverUserSeq: Long,
        index: Long?,
        size: Int
    ): List<FriendRequestSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                FriendRequestSummaryDto::class.java,
                fr.seq,
                fr.requesterUserSeq,
                u._nickname
            )
        )
            .from(fr)
            .join(u).on(u.seq.eq(fr.requesterUserSeq))
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(receiverUserSeq),
                ub.blockedUserSeq.eq(fr.requesterUserSeq),
                ub._deleted.isFalse
            )
            .where(
                fr.receiverUserSeq.eq(receiverUserSeq),
                fr._status.eq(PENDING),
                fr._deleted.isFalse,
                u._deleted.isFalse,
                ub.seq.isNull,
                index?.let { fr.seq.lt(it) }
            )
            .orderBy(fr.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findPendingByRequesterUserSeqAndCursor(
        requesterUserSeq: Long,
        index: Long?,
        size: Int
    ): List<FriendRequestSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                FriendRequestSummaryDto::class.java,
                fr.seq,
                fr.receiverUserSeq,
                u._nickname
            )
        )
            .from(fr)
            .join(u).on(u.seq.eq(fr.receiverUserSeq))
            .where(
                fr.requesterUserSeq.eq(requesterUserSeq),
                fr._status.eq(PENDING),
                fr._deleted.isFalse,
                u._deleted.isFalse,
                index?.let { fr.seq.lt(it) }
            )
            .orderBy(fr.seq.desc())
            .limit(size.toLong())
            .fetch()
    }
}
