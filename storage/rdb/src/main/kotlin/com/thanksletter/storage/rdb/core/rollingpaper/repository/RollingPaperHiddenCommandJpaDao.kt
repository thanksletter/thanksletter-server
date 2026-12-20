package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperHiddenJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperHiddenCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperHiddenCommandRepository {

    override fun save(rollingPaperHidden: RollingPaperHiddenJpaEntity): RollingPaperHiddenJpaEntity {
        entityManager.persist(rollingPaperHidden)
        return rollingPaperHidden
    }
}
