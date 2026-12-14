package com.thanksletter.storage.rdb.core.note.repository

interface NoteDraftQueryRepository {
    fun findSeqByUserSeqForUpdate(userSeq: Long): Long?

    fun findSeqByUserSeqAndDraftIdForUpdate(
        userSeq: Long,
        draftId: String
    ): Long?
}
