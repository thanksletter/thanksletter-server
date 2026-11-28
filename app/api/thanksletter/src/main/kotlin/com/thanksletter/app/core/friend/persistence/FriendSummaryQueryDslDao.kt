package com.thanksletter.app.core.friend.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.friend.persistence.dto.FriendSummaryDto
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity.userSocialAccountJpaEntity as usa
import org.springframework.stereotype.Repository

@Repository
internal class FriendSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : FriendSummaryQueryRepository {

    override fun findActiveBySourceAndCursor(
        source: Long,
        cursor: Long?,
        size: Int
    ): List<FriendSummaryDto> {
        val firstSocialAccount = QUserSocialAccountJpaEntity("firstSocialAccount")
        val firstSocialAccountSeq = JPAExpressions.select(firstSocialAccount.seq.min())
            .from(firstSocialAccount)
            .where(
                firstSocialAccount.userSeq.eq(f.target),
                firstSocialAccount._deleted.isFalse
            )
        val friends = queryFactory.select(
            Projections.constructor(
                FriendSummaryDto::class.java,
                f.seq,
                f.target,
                usa.nickname,
                f._createdAt
            )
        )
            .from(f)
            .join(u).on(u.seq.eq(f.target))
            .leftJoin(usa).on(usa.seq.eq(firstSocialAccountSeq))
            .where(
                f.source.eq(source),
                f._deleted.isFalse,
                u._deleted.isFalse,
                cursor?.let { f.seq.lt(it) }
            )
            .orderBy(f.seq.desc())
            .limit(size.toLong())
            .fetch()
        return friends
    }
}
