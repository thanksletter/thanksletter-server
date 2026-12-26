package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity
import jakarta.persistence.EntityManager
import jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
import org.springframework.stereotype.Repository

@Repository
internal class UserCommandJpaDao(
    private val entityManager: EntityManager
) : UserCommandRepository {

    companion object {
        private val NO_WAIT_LOCK_OPTIONS = mapOf("jakarta.persistence.lock.timeout" to 0)
    }

    override fun save(user: UserJpaEntity): UserJpaEntity {
        entityManager.persist(user)
        return user
    }

    override fun delete(user: UserJpaEntity) {
        entityManager.remove(user)
    }

    override fun lockWithoutWaitByUserSeq(userSeq: Long) {
        entityManager.find(
            UserJpaEntity::class.java,
            userSeq,
            PESSIMISTIC_WRITE,
            NO_WAIT_LOCK_OPTIONS
        )
    }
}
