package com.thanksletter.storage.rdb.core.friend.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import org.springframework.stereotype.Repository

@Repository
internal class FriendQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : FriendQueryRepository {

    override fun findByFirstUserSeqAndSecondUserSeq(
        firstUserSeq: Long,
        secondUserSeq: Long
    ): FriendJpaEntity? {
        val friend = queryFactory.selectFrom(f)
            .where(
                f.firstUserSeq.eq(firstUserSeq),
                f.secondUserSeq.eq(secondUserSeq)
            )
            .fetchOne()
        return friend
    }
}
