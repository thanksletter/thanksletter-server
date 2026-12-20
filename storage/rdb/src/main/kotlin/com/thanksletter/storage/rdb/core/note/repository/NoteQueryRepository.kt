package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import java.time.LocalDateTime

interface NoteQueryRepository {
    fun existsBySenderUserSeqAndDraftId(
        senderUserSeq: Long,
        draftId: String
    ): Boolean

    fun findReportTarget(
        noteSeq: Long,
        recipientUserSeq: Long
    ): NoteJpaEntity?

    fun findSeqsTrashedBefore(
        trashedBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findSeqsSenderTrashedBefore(
        trashedBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findUnreportedSeqsCreatedBefore(
        createdBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findReportResolvedSeqsCreatedBefore(
        createdBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findSeqsBySeqs(noteSeqs: List<Long>): List<Long>
}
