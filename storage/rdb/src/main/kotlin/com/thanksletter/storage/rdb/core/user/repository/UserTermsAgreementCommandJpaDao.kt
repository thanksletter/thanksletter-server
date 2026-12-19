package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserTermsAgreementJpaEntity
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class UserTermsAgreementCommandJpaDao(
    private val entityManager: EntityManager
) : UserTermsAgreementCommandRepository {

    override fun saveAll(userTermsAgreements: List<UserTermsAgreementJpaEntity>) {
        userTermsAgreements.forEach { userTermsAgreement -> entityManager.persist(userTermsAgreement) }
    }
}
