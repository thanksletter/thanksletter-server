package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperAnonymousParticipantJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class RollingPaperAnonymousParticipantCommandJpaDao(
    private val entityManager: EntityManager
) : RollingPaperAnonymousParticipantCommandRepository {

    override fun save(anonymousParticipant: RollingPaperAnonymousParticipantJpaEntity): RollingPaperAnonymousParticipantJpaEntity {
        entityManager.persist(anonymousParticipant)
        return anonymousParticipant
    }
}
