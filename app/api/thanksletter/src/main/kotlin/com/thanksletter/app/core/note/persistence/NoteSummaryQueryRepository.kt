package com.thanksletter.app.core.note.persistence

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import java.time.LocalDateTime

interface NoteSummaryQueryRepository {
    fun findReceivedByRecipientUserSeqAndCursor(
        recipientUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteReceivedSummaryDto>

    fun findReceivedDetailByNoteSeqAndRecipientUserSeq(
        noteSeq: Long,
        recipientUserSeq: Long
    ): NoteReceivedDetailDto?

    fun findReceivedSeqsByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long
    ): List<Long>

    fun findTrashSeqsByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long
    ): List<Long>

    fun findSentBySenderUserSeqAndCursor(
        senderUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteSentSummaryDto>

    fun findTrashByRecipientUserSeqAndTrashedAfterAndCursor(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        index: Long?,
        size: Int
    ): List<NoteTrashSummaryDto>
}
