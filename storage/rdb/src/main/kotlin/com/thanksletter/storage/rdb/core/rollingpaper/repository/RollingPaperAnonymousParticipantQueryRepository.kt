package com.thanksletter.storage.rdb.core.rollingpaper.repository

interface RollingPaperAnonymousParticipantQueryRepository {
    fun existsActiveByRollingPaperSeqAndAnonymousKeyHash(
        rollingPaperSeq: Long,
        anonymousKeyHash: String
    ): Boolean
}
