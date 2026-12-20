package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import jakarta.persistence.EntityManager
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import org.springframework.stereotype.Repository

@Repository
internal class FriendRequestCommandJpaDao(
    private val entityManager: EntityManager
) : FriendRequestCommandRepository {

    override fun save(friendRequest: FriendRequestJpaEntity): FriendRequestJpaEntity {
        entityManager.persist(friendRequest)
        return friendRequest
    }

    override fun refreshWithLock(friendRequest: FriendRequestJpaEntity) {
        entityManager.refresh(friendRequest, PESSIMISTIC_WRITE)
    }
}
