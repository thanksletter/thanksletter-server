package com.thanksletter.app.core.note.persistence

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto

interface NoteSummaryQueryRepository {
    fun findReceivedByRecipientUserSeqAndCursor(
        recipientUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteReceivedSummaryDto>
}
