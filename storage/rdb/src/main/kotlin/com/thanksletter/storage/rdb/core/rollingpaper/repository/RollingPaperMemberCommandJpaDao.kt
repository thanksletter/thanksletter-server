package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperMemberCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperMemberCommandRepository {

    override fun save(rollingPaperMember: RollingPaperMemberJpaEntity): RollingPaperMemberJpaEntity {
        entityManager.persist(rollingPaperMember)
        return rollingPaperMember
    }
}
