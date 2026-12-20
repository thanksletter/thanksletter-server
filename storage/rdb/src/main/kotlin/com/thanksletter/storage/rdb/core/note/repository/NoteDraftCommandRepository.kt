package com.thanksletter.storage.rdb.core.note.repository

import java.time.LocalDateTime

interface NoteDraftCommandRepository {
    fun upsertByUserSeqAndDraftId(
        userSeq: Long,
        draftId: String,
        recipientUserSeq: Long?,
        content: String,
        signature: String?,
        savedAt: LocalDateTime
    )

    fun deleteByUserSeqAndDraftId(
        userSeq: Long,
        draftId: String
    ): Long

    fun deleteBySeqs(noteDraftSeqs: List<Long>): Long

    fun deleteBySeqsAndSavedBefore(
        noteDraftSeqs: List<Long>,
        savedBefore: LocalDateTime
    ): Long
}
