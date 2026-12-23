package com.thanksletter.storage.rdb.core.guestnote.repository

import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import java.time.LocalDateTime

interface GuestNoteQueryRepository {
    fun findBySenderUserSeqAndDraftId(
        senderUserSeq: Long,
        draftId: String
    ): GuestNoteJpaEntity?

    fun existsByGuestNoteSeqAndPasswordHash(
        guestNoteSeq: Long,
        passwordHash: String?
    ): Boolean

    fun findUnacceptedSeqsExpiredBefore(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findAcceptedSeqsExpiredBefore(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findSeqsBySeqs(guestNoteSeqs: List<Long>): List<Long>
}
