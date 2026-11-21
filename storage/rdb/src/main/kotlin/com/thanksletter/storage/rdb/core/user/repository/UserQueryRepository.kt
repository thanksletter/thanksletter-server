package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity

interface UserQueryRepository {
    fun findActiveByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): UserJpaEntity?

    fun existsDeletedByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): Boolean
}
