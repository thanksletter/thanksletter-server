package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperCommandRepository {

    override fun save(rollingPaper: RollingPaperJpaEntity): RollingPaperJpaEntity {
        entityManager.persist(rollingPaper)
        return rollingPaper
    }
}
