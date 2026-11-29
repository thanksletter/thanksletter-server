package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperInvitationCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperInvitationCommandRepository {

    override fun save(rollingPaperInvitation: RollingPaperInvitationJpaEntity): RollingPaperInvitationJpaEntity {
        entityManager.persist(rollingPaperInvitation)
        return rollingPaperInvitation
    }
}
