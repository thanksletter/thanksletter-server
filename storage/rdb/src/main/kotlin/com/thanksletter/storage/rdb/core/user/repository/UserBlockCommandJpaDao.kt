package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserBlockJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class UserBlockCommandJpaDao(
    private val entityManager: EntityManager
) : UserBlockCommandRepository {

    override fun save(userBlock: UserBlockJpaEntity): UserBlockJpaEntity {
        entityManager.persist(userBlock)
        return userBlock
    }
}
