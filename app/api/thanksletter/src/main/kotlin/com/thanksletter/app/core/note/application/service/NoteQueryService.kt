package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.persistence.NoteDraftDetailQueryRepository
import com.thanksletter.app.core.note.persistence.NoteDraftSummaryQueryRepository
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
import com.thanksletter.app.core.note.persistence.dto.NoteDraftSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import com.thanksletter.domain.note.NoteRetention
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NoteQueryService(
    private val noteDraftDetailQueryRepository: NoteDraftDetailQueryRepository,
    private val noteDraftSummaryQueryRepository: NoteDraftSummaryQueryRepository,
    private val noteSummaryQueryRepository: NoteSummaryQueryRepository
) : NoteQueryUseCase {

    @Transactional(readOnly = true)
    override fun findReceivedNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NoteReceivedSummaryDto> {
        return noteSummaryQueryRepository.findReceivedByRecipientUserSeqAndCursor(
            recipientUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun findReceivedNoteSummariesByKeywordAndCursor(
        tlUser: ThanksLetterUser,
        keyword: String,
        cursor: Cursor
    ): List<NoteReceivedSummaryDto> {
        return noteSummaryQueryRepository.findReceivedByRecipientUserSeqAndKeywordAndCursor(
            recipientUserSeq = tlUser.userSeq,
            keyword = keyword,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun countUnreadReceivedNotes(tlUser: ThanksLetterUser): Long {
        return noteSummaryQueryRepository.countUnreadReceivedByRecipientUserSeq(recipientUserSeq = tlUser.userSeq)
    }

    @Transactional(readOnly = true)
    override fun findReceivedNoteDetailByNoteSeq(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        now: Instant
    ): NoteReceivedDetailDto {
        val detail = noteSummaryQueryRepository.findReceivedDetailByNoteSeqAndRecipientUserSeq(
            noteSeq = noteSeq,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = calculateTrashExpiredBefore(now = now)
        )
        return detail ?: throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findSentNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NoteSentSummaryDto> {
        return noteSummaryQueryRepository.findSentBySenderUserSeqAndCursor(
            senderUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun findSentNoteSummariesByKeywordAndCursor(
        tlUser: ThanksLetterUser,
        keyword: String,
        cursor: Cursor
    ): List<NoteSentSummaryDto> {
        return noteSummaryQueryRepository.findSentBySenderUserSeqAndKeywordAndCursor(
            senderUserSeq = tlUser.userSeq,
            keyword = keyword,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun findSentNoteDetailByNoteSeq(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        now: Instant
    ): NoteSentDetailDto {
        val detail = noteSummaryQueryRepository.findSentDetailByNoteSeqAndSenderUserSeq(
            noteSeq = noteSeq,
            senderUserSeq = tlUser.userSeq,
            trashedAfter = calculateTrashExpiredBefore(now = now)
        )
        return detail ?: throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findTrashNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor,
        now: Instant
    ): List<NoteTrashSummaryDto> {
        val trashedAfter = calculateTrashExpiredBefore(now = now)
        val receivedNotes = noteSummaryQueryRepository.findTrashByRecipientUserSeqAndTrashedAfterAndCursor(
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            index = cursor.index,
            size = cursor.limit
        )
        val sentNotes = noteSummaryQueryRepository.findTrashBySenderUserSeqAndTrashedAfterAndCursor(
            senderUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            index = cursor.index,
            size = cursor.limit
        )
        return (receivedNotes + sentNotes)
            .sortedByDescending { it.noteSeq }
            .take(cursor.limit)
    }

    @Transactional(readOnly = true)
    override fun countTrashNotes(tlUser: ThanksLetterUser, now: Instant): Long {
        val trashedAfter = calculateTrashExpiredBefore(now = now)
        val receivedCount = noteSummaryQueryRepository.countTrashByRecipientUserSeqAndTrashedAfter(
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter
        )
        val sentCount = noteSummaryQueryRepository.countTrashBySenderUserSeqAndTrashedAfter(
            senderUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter
        )
        return receivedCount + sentCount
    }

    private fun calculateTrashExpiredBefore(now: Instant): LocalDateTime {
        val expiredBefore = NoteRetention.calculateTrashExpiredBefore(now = now)
        return LocalDateTime.ofInstant(expiredBefore.truncatedTo(SECONDS), UTC)
    }

    @Transactional(readOnly = true)
    override fun findNoteDraftByDraftId(
        tlUser: ThanksLetterUser,
        draftId: String,
        now: Instant
    ): NoteDraftDto {
        val expiredBefore = NoteRetention.calculateDraftExpiredBefore(now = now)
        val draft = noteDraftDetailQueryRepository.findByUserSeqAndDraftIdAndSavedAfter(
            userSeq = tlUser.userSeq,
            draftId = draftId,
            savedAfter = LocalDateTime.ofInstant(expiredBefore.truncatedTo(SECONDS), UTC)
        )
        return draft ?: throw NoteTypeException.from(codeAndMessage = NOTE_DRAFT_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findNoteDraftSummaries(
        tlUser: ThanksLetterUser,
        now: Instant
    ): List<NoteDraftSummaryDto> {
        val expiredBefore = NoteRetention.calculateDraftExpiredBefore(now = now)
        return noteDraftSummaryQueryRepository.findByUserSeqAndSavedAfter(
            userSeq = tlUser.userSeq,
            savedAfter = LocalDateTime.ofInstant(expiredBefore.truncatedTo(SECONDS), UTC)
        )
    }
}
