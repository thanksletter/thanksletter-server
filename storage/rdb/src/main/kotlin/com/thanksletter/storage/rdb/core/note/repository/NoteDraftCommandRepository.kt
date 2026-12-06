package com.thanksletter.storage.rdb.core.note.repository

import java.time.LocalDateTime

interface NoteDraftCommandRepository {
    fun upsertByUserSeq(
        userSeq: Long,
        recipientUserSeq: Long?,
        content: String,
        signature: String?,
        savedAt: LocalDateTime
    )

    fun deleteByUserSeq(userSeq: Long): Long
}
