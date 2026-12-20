package com.thanksletter.storage.rdb.core.friend.repository

import com.querydsl.jpa.impl.JPAQueryFactory
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import com.thanksletter.storage.rdb.core.friend.entity.QFriendJpaEntity.friendJpaEntity as f
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class FriendCommandJpaDao(
    private val entityManager: EntityManager,
    private val queryFactory: JPAQueryFactory
) : FriendCommandRepository {

    override fun save(friend: FriendJpaEntity): FriendJpaEntity {
        entityManager.persist(friend)
        return friend
    }

    override fun deleteMemosBySource(source: Long) {
        queryFactory.update(f)
            .setNull(f._memo)
            .where(
                f.source.eq(source),
                f._memo.isNotNull
            )
            .execute()
    }

    override fun deleteMemosByTarget(target: Long) {
        queryFactory.update(f)
            .setNull(f._memo)
            .where(
                f.target.eq(target),
                f._memo.isNotNull
            )
            .execute()
    }
}
