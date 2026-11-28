package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class FriendRequestCommandJpaDao(
    private val entityManager: EntityManager
) : FriendRequestCommandRepository {

    override fun save(friendRequest: FriendRequestJpaEntity): FriendRequestJpaEntity {
        entityManager.persist(friendRequest)
        return friendRequest
    }
}
