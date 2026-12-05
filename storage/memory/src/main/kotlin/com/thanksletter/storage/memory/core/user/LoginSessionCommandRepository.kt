package com.thanksletter.storage.memory.core.user

import java.time.Duration

interface LoginSessionCommandRepository {
    fun save(
        userSeq: Long,
        sessionId: String,
        refreshToken: String,
        expiration: Duration
    )

    fun deleteByUserSeqAndSessionId(
        userSeq: Long,
        sessionId: String
    )
}
