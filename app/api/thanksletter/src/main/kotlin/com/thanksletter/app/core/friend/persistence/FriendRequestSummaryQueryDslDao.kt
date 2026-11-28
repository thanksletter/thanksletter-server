package com.thanksletter.app.core.friend.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestStatus.PENDING
import com.thanksletter.storage.rdb.core.friend.entity.QFriendRequestJpaEntity.friendRequestJpaEntity as fr
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity.userSocialAccountJpaEntity as usa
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
        val fsa = QUserSocialAccountJpaEntity("fsa")
        val fsaSeq = JPAExpressions.select(fsa.seq.min())
            .from(fsa)
            .where(
                fsa.userSeq.eq(fr.requesterUserSeq),
                fsa._deleted.isFalse
            )
        val friendRequests = queryFactory.select(
            Projections.constructor(
                FriendRequestSummaryDto::class.java,
                fr.seq,
                fr.requesterUserSeq,
                usa.nickname
            )
        )
            .from(fr)
            .join(u).on(u.seq.eq(fr.requesterUserSeq))
            .leftJoin(usa).on(usa.seq.eq(fsaSeq))
            .where(
                fr.receiverUserSeq.eq(receiverUserSeq),
                fr._status.eq(PENDING),
                fr._deleted.isFalse,
                u._deleted.isFalse,
                index?.let { fr.seq.lt(it) }
            )
            .orderBy(fr.seq.desc())
            .limit(size.toLong())
            .fetch()
        return friendRequests
    }
}
