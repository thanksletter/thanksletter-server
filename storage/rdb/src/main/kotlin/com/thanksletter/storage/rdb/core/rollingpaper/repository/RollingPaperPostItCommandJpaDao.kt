package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPostItCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperPostItCommandRepository {

    override fun save(postIt: RollingPaperPostItJpaEntity): RollingPaperPostItJpaEntity {
        entityManager.persist(postIt)
        return postIt
    }
}
