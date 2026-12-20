package com.thanksletter.storage.memory.core.user

import java.time.Duration

interface LoginSessionCommandRepository {
    fun save(
        userSeq: Long,
        sessionId: String,
        refreshToken: String,
        expiration: Duration
    )

    fun replaceRefreshToken(
        userSeq: Long,
        sessionId: String,
        currentRefreshToken: String,
        newRefreshToken: String,
        expiration: Duration,
        reuseGracePeriod: Duration
    ): String?

    fun deleteByUserSeqAndSessionId(
        userSeq: Long,
        sessionId: String
    )

    fun deleteAllByUserSeq(userSeq: Long)

    fun updateAgreedTermsVersions(
        userSeq: Long,
        sessionId: String,
        agreedTermsVersions: String
    )
}
