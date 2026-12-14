package com.thanksletter.storage.rdb.core.note.repository

interface NoteQueryRepository {
    fun existsBySenderUserSeqAndDraftId(
        senderUserSeq: Long,
        draftId: String
    ): Boolean
}
