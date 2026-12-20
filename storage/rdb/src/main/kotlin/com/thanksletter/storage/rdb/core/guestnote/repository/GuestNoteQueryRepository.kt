package com.thanksletter.storage.rdb.core.guestnote.repository

import java.time.LocalDateTime

interface GuestNoteQueryRepository {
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
