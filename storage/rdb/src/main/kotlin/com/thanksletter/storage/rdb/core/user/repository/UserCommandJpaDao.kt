package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class UserCommandJpaDao(
    private val entityManager: EntityManager
) : UserCommandRepository {

    override fun save(user: UserJpaEntity): UserJpaEntity {
        entityManager.persist(user)
        return user
    }

    override fun delete(user: UserJpaEntity) {
        entityManager.remove(user)
    }
}
