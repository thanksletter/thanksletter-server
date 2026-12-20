package com.thanksletter.app.core.friend.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import org.springframework.stereotype.Repository

@Repository
internal class FriendSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : FriendSummaryQueryRepository {

    override fun findActiveBySourceAndCursor(
        source: Long,
        index: Long?,
        size: Int
    ): List<FriendSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                FriendSummaryDto::class.java,
                f.seq,
                f.target,
                u._nickname,
                u._statusMessage,
                f._memo
            )
        )
            .from(f)
            .join(u).on(u.seq.eq(f.target))
            .where(
                f.source.eq(source),
                f._deleted.isFalse,
                u._deleted.isFalse,
                index?.let { f.seq.lt(it) }
            )
            .orderBy(f.seq.desc())
            .limit(size.toLong())
            .fetch()
    }

    override fun findActiveExceptBlockedBySourceAndCursor(
        source: Long,
        index: Long?,
        size: Int
    ): List<FriendSummaryDto> {
        return queryFactory.select(
            Projections.constructor(
                FriendSummaryDto::class.java,
                f.seq,
                f.target,
                u._nickname,
                u._statusMessage,
                f._memo
            )
        )
            .from(f)
            .join(u).on(u.seq.eq(f.target))
            .leftJoin(ub).on(
                ub.blockerUserSeq.eq(source),
                ub.blockedUserSeq.eq(f.target),
                ub._deleted.isFalse
            )
            .where(
                f.source.eq(source),
                f._deleted.isFalse,
                u._deleted.isFalse,
                ub.seq.isNull,
                index?.let { f.seq.lt(it) }
            )
            .orderBy(f.seq.desc())
            .limit(size.toLong())
            .fetch()
    }
}
