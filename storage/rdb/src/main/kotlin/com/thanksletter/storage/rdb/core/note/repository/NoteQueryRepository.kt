package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import java.time.LocalDateTime

interface NoteQueryRepository {
    fun existsBySenderUserSeqAndDraftId(
        senderUserSeq: Long,
        draftId: String
    ): Boolean

    fun findReportTargetForUpdate(
        noteSeq: Long,
        recipientUserSeq: Long
    ): NoteJpaEntity?

    fun findSeqsTrashedBeforeForUpdate(
        trashedBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findSeqsSenderTrashedBeforeForUpdate(
        trashedBefore: LocalDateTime,
        size: Int
    ): List<Long>

    fun findSeqsCreatedBeforeForUpdate(
        createdBefore: LocalDateTime,
        size: Int
    ): List<Long>
}
