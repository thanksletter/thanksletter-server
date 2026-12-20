package com.thanksletter.app.core.note.persistence

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import java.time.LocalDateTime

interface NoteSummaryQueryRepository {
    fun findReceivedByRecipientUserSeqAndCursor(
        recipientUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteReceivedSummaryDto>

    fun findReceivedByRecipientUserSeqAndKeywordAndCursor(
        recipientUserSeq: Long,
        keyword: String,
        index: Long?,
        size: Int
    ): List<NoteReceivedSummaryDto>

    fun countUnreadReceivedByRecipientUserSeq(recipientUserSeq: Long): Long

    fun findReceivedDetailByNoteSeqAndRecipientUserSeq(
        noteSeq: Long,
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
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

    fun findVisibleSentSeqsByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): List<Long>

    fun findTrashOrDeletedSeqsByNoteSeqsAndSenderUserSeq(
        noteSeqs: List<Long>,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): List<Long>

    fun findSentBySenderUserSeqAndCursor(
        senderUserSeq: Long,
        index: Long?,
        size: Int
    ): List<NoteSentSummaryDto>

    fun findSentBySenderUserSeqAndKeywordAndCursor(
        senderUserSeq: Long,
        keyword: String,
        index: Long?,
        size: Int
    ): List<NoteSentSummaryDto>

    fun findSentDetailByNoteSeqAndSenderUserSeq(
        noteSeq: Long,
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): NoteSentDetailDto?

    fun countTrashByRecipientUserSeqAndTrashedAfter(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime
    ): Long

    fun findTrashByRecipientUserSeqAndTrashedAfterAndCursor(
        recipientUserSeq: Long,
        trashedAfter: LocalDateTime,
        index: Long?,
        size: Int
    ): List<NoteTrashSummaryDto>

    fun countTrashBySenderUserSeqAndTrashedAfter(
        senderUserSeq: Long,
        trashedAfter: LocalDateTime
    ): Long

    fun findTrashBySenderUserSeqAndTrashedAfterAndCursor(
        senderUserSeq: Long,
        trashedAfter: LocalDateTime,
        index: Long?,
        size: Int
    ): List<NoteTrashSummaryDto>
}
