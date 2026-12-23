package com.thanksletter.storage.rdb.core.guestnote.repository

import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import java.time.LocalDateTime

interface GuestNoteCommandRepository {
    fun save(guestNote: GuestNoteJpaEntity): GuestNoteJpaEntity

    fun changeUnacceptedByGuestNoteSeq(
        guestNoteSeq: Long,
        content: String,
        signature: String,
        passwordHash: String?,
        changedAt: LocalDateTime
    ): Long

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

    fun claimByGuestNoteSeqAndPasswordHash(
        guestNoteSeq: Long,
        acceptedUserSeq: Long,
        passwordHash: String?,
        acceptedAt: LocalDateTime
    ): Long

    fun markAcceptedNoteByGuestNoteSeqAndAcceptedUserSeq(
        guestNoteSeq: Long,
        acceptedUserSeq: Long,
        acceptedNoteSeq: Long
    ): Long

    fun deleteUnacceptedByGuestNoteSeqAndSenderUserSeq(
        guestNoteSeq: Long,
        senderUserSeq: Long
    ): Long

    fun deleteBySeqs(guestNoteSeqs: List<Long>): Long

    fun deleteUnacceptedBySeqsAndExpiredBefore(
        guestNoteSeqs: List<Long>,
        expiredBefore: LocalDateTime
    ): Long
}
