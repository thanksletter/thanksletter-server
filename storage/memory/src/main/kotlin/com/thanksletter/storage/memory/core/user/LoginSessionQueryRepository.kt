package com.thanksletter.storage.memory.core.user

interface LoginSessionQueryRepository {
    fun existsByUserSeqAndSessionId(
        userSeq: Long,
        sessionId: String
    ): Boolean
}
