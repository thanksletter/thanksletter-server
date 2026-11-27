package com.thanksletter.storage.rdb.core.rollingpaper.repository

interface RollingPaperMemberQueryRepository {
    fun existsActiveByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): Boolean
}
