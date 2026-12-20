package com.thanksletter.storage.rdb.core.rollingpaper.repository

import java.time.LocalDateTime

interface RollingPaperPasswordFailureQueryRepository {
    fun findLockedUntilByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): LocalDateTime?
}
