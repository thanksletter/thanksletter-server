package com.thanksletter.storage.rdb.core.user.repository

import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity

interface UserQueryRepository {
    fun existsActiveByUserSeq(userSeq: Long): Boolean

    fun existsByUid(uid: String): Boolean

    fun findActiveByUid(uid: String): UserJpaEntity?

    fun findActiveByUserSeqForUpdate(userSeq: Long): UserJpaEntity?

    fun findActiveByUserSeq(userSeq: Long): UserJpaEntity?

    fun findActiveByUserSeqs(userSeqs: Collection<Long>): List<UserJpaEntity>

    fun findActiveByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): UserJpaEntity?

    fun existsDeletedByProviderAndProviderSubject(
        provider: String,
        providerSubject: String
    ): Boolean
}
