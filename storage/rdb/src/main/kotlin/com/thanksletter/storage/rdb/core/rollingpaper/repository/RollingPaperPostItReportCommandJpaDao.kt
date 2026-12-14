package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItReportJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperPostItReportCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperPostItReportCommandRepository {

    override fun save(postItReport: RollingPaperPostItReportJpaEntity): RollingPaperPostItReportJpaEntity {
        entityManager.persist(postItReport)
        return postItReport
    }
}
