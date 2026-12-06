package com.thanksletter.app.core.note.persistence

import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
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

    fun findVisibleReceivedSeqsByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
    ): List<Long>

    fun findTrashOrDeletedSeqsByNoteSeqsAndRecipientUserSeq(
        noteSeqs: List<Long>,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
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

    fun findDraftByUserSeq(userSeq: Long): NoteDraftDto?
}
