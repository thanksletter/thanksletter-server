package com.thanksletter.storage.rdb.core.friend.repository

import com.thanksletter.storage.rdb.core.friend.entity.FriendInvitationJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class FriendInvitationCommandJpaDao(
    private val entityManager: EntityManager
) : FriendInvitationCommandRepository {

    override fun save(friendInvitation: FriendInvitationJpaEntity): FriendInvitationJpaEntity {
        entityManager.persist(friendInvitation)
        return friendInvitation
    }
}
