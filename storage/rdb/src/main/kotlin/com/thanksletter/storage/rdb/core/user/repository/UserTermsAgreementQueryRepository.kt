package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserTermsAgreementJpaEntity

interface UserTermsAgreementQueryRepository {
    fun findAllByUserSeq(userSeq: Long): List<UserTermsAgreementJpaEntity>
}
