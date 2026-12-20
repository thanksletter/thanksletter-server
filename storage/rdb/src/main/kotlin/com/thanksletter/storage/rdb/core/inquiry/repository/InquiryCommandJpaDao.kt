package com.thanksletter.storage.rdb.core.inquiry.repository

import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class InquiryCommandJpaDao(
    private val entityManager: EntityManager
) : InquiryCommandRepository {

    override fun save(inquiry: InquiryJpaEntity): InquiryJpaEntity {
        entityManager.persist(inquiry)
        return inquiry
    }
}
