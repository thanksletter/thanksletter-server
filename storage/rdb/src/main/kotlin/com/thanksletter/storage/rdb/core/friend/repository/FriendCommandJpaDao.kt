package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class FriendCommandJpaDao(
    private val entityManager: EntityManager
) : FriendCommandRepository {

    override fun save(friend: FriendJpaEntity): FriendJpaEntity {
        entityManager.persist(friend)
        return friend
    }
}
