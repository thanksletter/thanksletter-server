package com.thanksletter.storage.rdb.core.guestnote.repository

import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import java.time.LocalDateTime

interface GuestNoteCommandRepository {
    fun save(guestNote: GuestNoteJpaEntity): GuestNoteJpaEntity

    fun increaseFailedAttemptCountByGuestNoteSeq(
        guestNoteSeq: Long,
        failedAt: LocalDateTime
    ): Long

    fun lockByGuestNoteSeqAndMaxFailedAttempts(
        guestNoteSeq: Long,
        maxFailedAttempts: Int,
        lockedUntil: LocalDateTime,
        lockedAt: LocalDateTime
    ): Long

    fun resetFailedAttemptCountByGuestNoteSeq(
        guestNoteSeq: Long,
        resetAt: LocalDateTime
    ): Long
}
