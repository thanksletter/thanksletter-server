package com.thanksletter.storage.rdb.core.note.repository

import java.time.LocalDateTime

interface NoteDraftQueryRepository {
    fun findLatestSeqByUserSeqForUpdate(userSeq: Long): Long?

    fun countByUserSeqAndSavedAfter(
        userSeq: Long,
        savedAfter: LocalDateTime
    ): Long

    fun existsByUserSeqAndDraftIdAndSavedAfter(
        userSeq: Long,
        draftId: String,
        savedAfter: LocalDateTime
    ): Boolean

    fun findSeqByUserSeqAndDraftIdForUpdate(
        userSeq: Long,
        draftId: String
    ): Long?

    fun findSeqsSavedBeforeForUpdate(
        savedBefore: LocalDateTime,
        size: Int
    ): List<Long>
}
