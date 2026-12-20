package com.thanksletter.storage.rdb.core.user.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import com.thanksletter.storage.rdb.core.user.entity.UserBlockJpaEntity
import org.springframework.stereotype.Repository

@Repository
internal class UserBlockQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserBlockQueryRepository {

    override fun findByBlockerUserSeqAndBlockedUserSeq(
        blockerUserSeq: Long,
        blockedUserSeq: Long
    ): UserBlockJpaEntity? {
        return queryFactory.selectFrom(ub)
            .where(
                ub.blockerUserSeq.eq(blockerUserSeq),
                ub.blockedUserSeq.eq(blockedUserSeq)
            )
            .fetchOne()
    }

    override fun existsActiveByBlockerUserSeqAndBlockedUserSeq(
        blockerUserSeq: Long,
        blockedUserSeq: Long
    ): Boolean {
        val blockSeq = queryFactory.select(ub.seq)
            .from(ub)
            .where(
                ub.blockerUserSeq.eq(blockerUserSeq),
                ub.blockedUserSeq.eq(blockedUserSeq),
                ub._deleted.isFalse
            )
            .fetchFirst()
        return blockSeq != null
    }

    override fun findActiveBlockedUserSeqsByBlockerUserSeq(blockerUserSeq: Long): List<Long> {
        return queryFactory.select(ub.blockedUserSeq)
            .from(ub)
            .where(
                ub.blockerUserSeq.eq(blockerUserSeq),
                ub._deleted.isFalse
            )
            .fetch()
    }
}
