package com.thanksletter.storage.rdb.core.note.repository

import java.time.LocalDateTime

interface NoteDraftQueryRepository {
    fun findSeqByUserSeqForUpdate(userSeq: Long): Long?

    fun findSeqByUserSeqAndDraftIdForUpdate(
        userSeq: Long,
        draftId: String
    ): Long?

    fun findSeqsSavedBeforeForUpdate(
        savedBefore: LocalDateTime,
        size: Int
    ): List<Long>
}
