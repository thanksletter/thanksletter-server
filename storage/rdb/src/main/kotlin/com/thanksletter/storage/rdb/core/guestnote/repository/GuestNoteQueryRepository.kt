package com.thanksletter.storage.rdb.core.guestnote.repository

import java.time.LocalDateTime

interface GuestNoteQueryRepository {
    fun findUnacceptedSeqsExpiredBeforeForUpdate(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findAcceptedSeqsExpiredBeforeForUpdate(
        expiredBefore: LocalDateTime,
        size: Int
    ): List<Long>
}
