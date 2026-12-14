package com.thanksletter.storage.rdb.core.friend.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.friend.entity.FriendInvitationJpaEntity
import com.thanksletter.storage.rdb.core.friend.entity.QFriendInvitationJpaEntity.friendInvitationJpaEntity as fi
import org.springframework.stereotype.Repository

@Repository
internal class FriendInvitationQueryDslDao(
    private val queryFactory: JPAQueryFactory
) : FriendInvitationQueryRepository {

    override fun findActiveByInviterUserSeq(inviterUserSeq: Long): FriendInvitationJpaEntity? {
        return queryFactory.selectFrom(fi)
            .where(
                fi.inviterUserSeq.eq(inviterUserSeq),
                fi._deleted.isFalse
            )
            .fetchOne()
    }

    override fun findActiveByToken(token: String): FriendInvitationJpaEntity? {
        return queryFactory.selectFrom(fi)
            .where(
                fi.token.eq(token),
                fi._deleted.isFalse
            )
            .fetchOne()
    }
}
