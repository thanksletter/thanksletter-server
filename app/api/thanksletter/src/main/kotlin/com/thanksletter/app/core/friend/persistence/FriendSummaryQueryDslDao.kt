package com.thanksletter.app.core.friend.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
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
        val friends = queryFactory.select(
            Projections.constructor(
                FriendSummaryDto::class.java,
                f.seq,
                f.target,
                u._nickname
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
        return friends
    }
}
