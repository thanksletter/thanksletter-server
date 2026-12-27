package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.domain.note.NoteRetention
import com.thanksletter.domain.note.NoteSeqs
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NoteTrashCommandService(
    private val noteCommandRepository: NoteCommandRepository,
    private val noteSummaryQueryRepository: NoteSummaryQueryRepository
) : NoteTrashCommandUseCase {

    @Transactional
    override fun removeReceivedNotes(
        tlUser: ThanksLetterUser,
        command: NoteRemoveCommand
    ) {
        val receivedNoteSeqs = noteSummaryQueryRepository.findVisibleReceivedSeqsByNoteSeqsAndRecipientUserSeq(
            noteSeqs = command.noteSeqs,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = calculateTrashExpiredBefore(now = command.trashedAt)
        )
        if (!NoteSeqs(values = command.noteSeqs).isAllIn(foundNoteSeqs = receivedNoteSeqs)) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        noteCommandRepository.moveToTrashByNoteSeqsAndRecipientUserSeq(
            noteSeqs = command.noteSeqs,
            recipientUserSeq = tlUser.userSeq,
            trashedAt = LocalDateTime.ofInstant(command.trashedAt.truncatedTo(SECONDS), UTC)
        )
    }

    @Transactional
    override fun removeSentNotes(
        tlUser: ThanksLetterUser,
        command: NoteRemoveCommand
    ) {
        val sentNoteSeqs = noteSummaryQueryRepository.findVisibleSentSeqsByNoteSeqsAndSenderUserSeq(
            noteSeqs = command.noteSeqs,
            senderUserSeq = tlUser.userSeq,
            trashedAfter = calculateTrashExpiredBefore(now = command.trashedAt)
        )
        if (!NoteSeqs(values = command.noteSeqs).isAllIn(foundNoteSeqs = sentNoteSeqs)) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        noteCommandRepository.moveToTrashByNoteSeqsAndSenderUserSeq(
            noteSeqs = command.noteSeqs,
            senderUserSeq = tlUser.userSeq,
            trashedAt = LocalDateTime.ofInstant(command.trashedAt.truncatedTo(SECONDS), UTC)
        )
    }

    @Transactional
    override fun restoreTrashNotes(
        tlUser: ThanksLetterUser,
        command: NoteRestoreCommand
    ) {
        val trashedAfter = calculateTrashExpiredBefore(now = command.restoredAt)
        val receivedNoteSeqs = noteSummaryQueryRepository.findVisibleReceivedSeqsByNoteSeqsAndRecipientUserSeq(
            noteSeqs = command.noteSeqs,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter
        )
        val sentNoteSeqs = noteSummaryQueryRepository.findVisibleSentSeqsByNoteSeqsAndSenderUserSeq(
            noteSeqs = command.noteSeqs,
            senderUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter
        )
        if (!NoteSeqs(values = command.noteSeqs).isAllIn(foundNoteSeqs = receivedNoteSeqs + sentNoteSeqs)) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        val restoredAt = LocalDateTime.ofInstant(command.restoredAt.truncatedTo(SECONDS), UTC)
        noteCommandRepository.restoreFromTrashByNoteSeqsAndRecipientUserSeq(
            noteSeqs = command.noteSeqs,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            restoredAt = restoredAt
        )
        noteCommandRepository.restoreFromTrashByNoteSeqsAndSenderUserSeq(
            noteSeqs = command.noteSeqs,
            senderUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            restoredAt = restoredAt
        )
    }

    @Transactional
    override fun deleteTrashNotes(
        tlUser: ThanksLetterUser,
        command: NotePermanentDeleteCommand
    ) {
        val trashedAfter = calculateTrashExpiredBefore(now = command.deletedAt)
        val receivedNoteSeqs = noteSummaryQueryRepository.findTrashOrDeletedSeqsByNoteSeqsAndRecipientUserSeq(
            noteSeqs = command.noteSeqs,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter
        )
        val sentNoteSeqs = noteSummaryQueryRepository.findTrashOrDeletedSeqsByNoteSeqsAndSenderUserSeq(
            noteSeqs = command.noteSeqs,
            senderUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter
        )
        if (!NoteSeqs(values = command.noteSeqs).isAllIn(foundNoteSeqs = receivedNoteSeqs + sentNoteSeqs)) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        val deletedAt = LocalDateTime.ofInstant(command.deletedAt.truncatedTo(SECONDS), UTC)
        noteCommandRepository.deleteTrashByNoteSeqsAndRecipientUserSeq(
            noteSeqs = command.noteSeqs,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            deletedAt = deletedAt
        )
        noteCommandRepository.deleteTrashByNoteSeqsAndSenderUserSeq(
            noteSeqs = command.noteSeqs,
            senderUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            deletedAt = deletedAt
        )
    }

    @Transactional
    override fun emptyTrash(
        tlUser: ThanksLetterUser,
        deletedAt: Instant
    ) {
        val trashedAfter = calculateTrashExpiredBefore(now = deletedAt)
        val storedDeletedAt = LocalDateTime.ofInstant(deletedAt.truncatedTo(SECONDS), UTC)
        noteCommandRepository.deleteTrashByRecipientUserSeq(
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            deletedAt = storedDeletedAt
        )
        noteCommandRepository.deleteTrashBySenderUserSeq(
            senderUserSeq = tlUser.userSeq,
            trashedAfter = trashedAfter,
            deletedAt = storedDeletedAt
        )
    }

    private fun calculateTrashExpiredBefore(now: Instant): LocalDateTime {
        val expiredBefore = NoteRetention.calculateTrashExpiredBefore(now = now)
        return LocalDateTime.ofInstant(expiredBefore.truncatedTo(SECONDS), UTC)
    }
}
