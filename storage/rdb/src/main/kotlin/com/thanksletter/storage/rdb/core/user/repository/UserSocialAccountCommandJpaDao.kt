package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class UserSocialAccountCommandJpaDao(
    private val entityManager: EntityManager
) : UserSocialAccountCommandRepository {

    override fun save(userSocialAccount: UserSocialAccountJpaEntity) {
        entityManager.persist(userSocialAccount)
    }

    override fun deleteAllByUserSeq(userSeq: Long) {
        entityManager.createQuery("DELETE FROM UserSocialAccountJpaEntity usa WHERE usa.userSeq = :userSeq")
            .setParameter("userSeq", userSeq)
            .executeUpdate()
    }
}
