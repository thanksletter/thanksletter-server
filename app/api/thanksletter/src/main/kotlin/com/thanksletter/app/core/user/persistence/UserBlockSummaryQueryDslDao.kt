package com.thanksletter.app.core.user.persistence

import com.querydsl.core.types.Projections
import com.querydsl.jpa.JPAExpressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.app.core.user.persistence.dto.UserBlockSummaryDto
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.QUserJpaEntity.userJpaEntity as u
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity
import com.thanksletter.storage.rdb.core.user.entity.QUserSocialAccountJpaEntity.userSocialAccountJpaEntity as usa
import org.springframework.stereotype.Repository

@Repository
internal class UserBlockSummaryQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserBlockSummaryQueryRepository {

    override fun findActiveByBlockerUserSeqAndCursor(
        blockerUserSeq: Long,
        index: Long?,
        size: Int
    ): List<UserBlockSummaryDto> {
        val firstSocialAccount = QUserSocialAccountJpaEntity("firstSocialAccount")
        val firstSocialAccountSeq = JPAExpressions.select(firstSocialAccount.seq.min())
            .from(firstSocialAccount)
            .where(
                firstSocialAccount.userSeq.eq(ub.blockedUserSeq),
                firstSocialAccount._deleted.isFalse
            )
        val userBlocks = queryFactory.select(
            Projections.constructor(
                UserBlockSummaryDto::class.java,
                ub.seq,
                ub.blockedUserSeq,
                usa.nickname
            )
        )
            .from(ub)
            .join(u).on(u.seq.eq(ub.blockedUserSeq))
            .leftJoin(usa).on(usa.seq.eq(firstSocialAccountSeq))
            .where(
                ub.blockerUserSeq.eq(blockerUserSeq),
                ub._deleted.isFalse,
                u._deleted.isFalse,
                index?.let { ub.seq.lt(it) }
            )
            .orderBy(ub.seq.desc())
            .limit(size.toLong())
            .fetch()
        return userBlocks
    }
}
