package com.thanksletter.storage.rdb.core.rollingpaper.repository

import java.time.LocalDateTime

interface RollingPaperPasswordFailureCommandRepository {
    fun increaseFailedAttemptCountByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long,
        failedAt: LocalDateTime
    )

    fun lockByRollingPaperSeqAndUserSeqAndMaxFailedAttempts(
        rollingPaperSeq: Long,
        userSeq: Long,
        maxFailedAttempts: Int,
        lockedUntil: LocalDateTime,
        lockedAt: LocalDateTime
    ): Long

    fun updateLockedAttemptAtByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long,
        attemptedAt: LocalDateTime
    ): Long

    fun resetFailedAttemptCountByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long,
        resetAt: LocalDateTime
    ): Long
}
