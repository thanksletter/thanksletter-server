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
        val userBlock = queryFactory.selectFrom(ub)
            .where(
                ub.blockerUserSeq.eq(blockerUserSeq),
                ub.blockedUserSeq.eq(blockedUserSeq)
            )
            .fetchOne()
        return userBlock
    }

    override fun existsActiveBySourceAndTarget(
        source: Long,
        target: Long
    ): Boolean {
        val blockSeq = queryFactory.select(ub.seq)
            .from(ub)
            .where(
                ub.blockerUserSeq.eq(source).and(ub.blockedUserSeq.eq(target))
                    .or(ub.blockerUserSeq.eq(target).and(ub.blockedUserSeq.eq(source))),
                ub._deleted.isFalse
            )
            .fetchFirst()
        return blockSeq != null
    }
}
