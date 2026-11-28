package com.thanksletter.storage.rdb.core.shorturl.repository

import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class ShortUrlCommandJpaDao(
    private val entityManager: EntityManager
) : ShortUrlCommandRepository {

    companion object {
        private const val INSERT_IGNORING_DUPLICATE_SQL = "INSERT INTO short_url (code, target_type, target_token) VALUES (:code, :targetType, :targetToken) ON DUPLICATE KEY UPDATE seq = seq"
    }

    override fun insertIgnoringDuplicate(
        code: String,
        targetType: ShortUrlTargetType,
        targetToken: String
    ) {
        entityManager.createNativeQuery(INSERT_IGNORING_DUPLICATE_SQL)
            .setParameter("code", code)
            .setParameter("targetType", targetType.name)
            .setParameter("targetToken", targetToken)
            .executeUpdate()
    }
}
