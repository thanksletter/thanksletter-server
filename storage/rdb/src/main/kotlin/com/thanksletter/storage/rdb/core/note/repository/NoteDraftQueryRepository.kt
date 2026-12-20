package com.thanksletter.storage.rdb.core.note.repository

import java.time.LocalDateTime

interface NoteDraftQueryRepository {
    fun countByUserSeqAndSavedAfter(
        userSeq: Long,
        savedAfter: LocalDateTime
    ): Long

    fun existsByUserSeqAndDraftIdAndSavedAfter(
        userSeq: Long,
        draftId: String,
        savedAfter: LocalDateTime
    ): Boolean

    fun findSeqByUserSeqAndDraftId(
        userSeq: Long,
        draftId: String
    ): Long?

    fun findSeqsSavedBefore(
        savedBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findSeqsBySeqs(noteDraftSeqs: List<Long>): List<Long>
}
