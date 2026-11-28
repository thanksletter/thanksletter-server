package com.thanksletter.storage.rdb.core.user.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.user.entity.QUserBlockJpaEntity.userBlockJpaEntity as ub
import org.springframework.stereotype.Repository

@Repository
internal class UserBlockQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : UserBlockQueryRepository {

    override fun existsActiveByUserSeqAndOtherUserSeq(
        userSeq: Long,
        otherUserSeq: Long
    ): Boolean {
        val blockSeq = queryFactory.select(ub.seq)
            .from(ub)
            .where(
                ub.blockerUserSeq.eq(userSeq).and(ub.blockedUserSeq.eq(otherUserSeq))
                    .or(ub.blockerUserSeq.eq(otherUserSeq).and(ub.blockedUserSeq.eq(userSeq))),
                ub._deleted.isFalse
            )
            .fetchFirst()
        return blockSeq != null
    }
}
