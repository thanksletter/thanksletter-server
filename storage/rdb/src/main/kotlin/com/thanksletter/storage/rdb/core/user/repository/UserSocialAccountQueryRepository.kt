package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserSocialAccountJpaEntity

interface UserSocialAccountQueryRepository {
    fun findActiveByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): UserSocialAccountJpaEntity?

    fun findActiveByUserSeq(userSeq: Long): UserSocialAccountJpaEntity?

    fun findActiveByUserSeqs(userSeqs: List<Long>): List<UserSocialAccountJpaEntity>
}
