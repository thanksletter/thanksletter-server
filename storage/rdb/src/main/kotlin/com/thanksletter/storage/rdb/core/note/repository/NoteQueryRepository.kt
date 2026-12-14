package com.thanksletter.storage.rdb.core.note.repository

import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity

interface NoteQueryRepository {
    fun existsBySenderUserSeqAndDraftId(
        senderUserSeq: Long,
        draftId: String
    ): Boolean

    fun findReportTargetForUpdate(
        noteSeq: Long,
        recipientUserSeq: Long
    ): NoteJpaEntity?
}
