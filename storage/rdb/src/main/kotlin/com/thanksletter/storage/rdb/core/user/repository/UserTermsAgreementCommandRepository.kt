package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserTermsAgreementJpaEntity

interface UserTermsAgreementCommandRepository {
    fun saveAll(userTermsAgreements: List<UserTermsAgreementJpaEntity>)
}
