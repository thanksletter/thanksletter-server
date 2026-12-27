package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_REPORTED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.note.NoteRetention
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteQueryRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteReportCommandRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NoteCommandService(
    private val noteCommandRepository: NoteCommandRepository,
    private val noteSummaryQueryRepository: NoteSummaryQueryRepository,
    private val noteQueryRepository: NoteQueryRepository,
    private val noteReportCommandRepository: NoteReportCommandRepository,
    private val noteDraftCommandService: NoteDraftCommandUseCase,
    private val imageCommandService: ImageCommandUseCase,
    private val notificationCommandService: NotificationCommandUseCase,
    private val noteValidator: NoteValidator
) : NoteCommandUseCase {

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun sendNote(
        tlUser: ThanksLetterUser,
        command: NoteSendCommand
    ): Long {
        val senderUserSeq = tlUser.userSeq
        val recipientUserSeq = command.recipientUserSeq
        command.draftId?.let {
            noteValidator.validateUnsentDraft(
                tlUser = tlUser,
                draftId = it
            )
        }
        noteValidator.validateRecipient(
            tlUser = tlUser,
            recipientUserSeq = recipientUserSeq
        )
        val newNote = NoteJpaEntity(
            senderUserSeq = senderUserSeq,
            recipientUserSeq = recipientUserSeq,
            content = command.content,
            draftId = command.draftId,
            signature = command.signature
        )
        val note = noteCommandRepository.save(note = newNote)
        val noteSeq = note.seq!!
        // 같은 작성 건의 임시 저장 사진을 먼저 떼어 내야 발송한 쪽지에 다시 연결할 수 있다.
        command.draftId?.let {
            noteDraftCommandService.deleteNoteDraft(
                tlUser = tlUser,
                draftId = it
            )
        }
        val imageAttachCommand = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = noteSeq,
            fileIds = command.fileIds
        )
        imageCommandService.attachImages(
            userSeq = senderUserSeq,
            command = imageAttachCommand
        )
        val notificationCreateCommand = NotificationCreateCommand(
            userSeq = recipientUserSeq,
            type = NOTE_RECEIVED,
            actorUserSeq = senderUserSeq,
            targetId = noteSeq.toString()
        )
        notificationCommandService.createNotification(command = notificationCreateCommand)
        return noteSeq
    }

    @Transactional
    override fun createNoteByGuestNote(command: NoteGuestNoteCreateCommand): Long {
        val newNote = NoteJpaEntity(
            senderUserSeq = command.senderUserSeq,
            recipientUserSeq = command.recipientUserSeq,
            content = command.content,
            signature = command.signature
        )
        val note = noteCommandRepository.save(note = newNote)
        val noteSeq = note.seq!!
        noteCommandRepository.changeCreatedAtByNoteSeq(
            noteSeq = noteSeq,
            createdAt = LocalDateTime.ofInstant(command.sentAt.truncatedTo(SECONDS), UTC)
        )
        return noteSeq
    }

    @Transactional
    override fun readReceivedNote(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        readAt: Instant
    ) {
        val detail = noteSummaryQueryRepository.findReceivedDetailByNoteSeqAndRecipientUserSeq(
            noteSeq = noteSeq,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = calculateTrashExpiredBefore(now = readAt)
        )
        if (detail == null) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        noteCommandRepository.markReadByNoteSeq(
            noteSeq = noteSeq,
            readAt = LocalDateTime.ofInstant(readAt.truncatedTo(SECONDS), UTC)
        )
    }

    @Transactional
    override fun unreadReceivedNote(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        unreadAt: Instant
    ) {
        val detail = noteSummaryQueryRepository.findReceivedDetailByNoteSeqAndRecipientUserSeq(
            noteSeq = noteSeq,
            recipientUserSeq = tlUser.userSeq,
            trashedAfter = calculateTrashExpiredBefore(now = unreadAt)
        )
        if (detail == null) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        noteCommandRepository.markUnreadByNoteSeq(
            noteSeq = noteSeq,
            unreadAt = LocalDateTime.ofInstant(unreadAt.truncatedTo(SECONDS), UTC)
        )
    }

    @Transactional
    @DistributedLock(
        name = "note-report",
        keys = ["userSeq", "noteSeq"],
        waitTime = 3
    )
    override fun reportReceivedNote(
        tlUser: ThanksLetterUser,
        command: NoteReportCommand
    ) {
        val note = noteQueryRepository.findReportTarget(
            noteSeq = command.noteSeq,
            recipientUserSeq = tlUser.userSeq
        ) ?: throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        if (note.isReportedBy(userSeq = tlUser.userSeq)) {
            throw NoteTypeException.from(codeAndMessage = NOTE_ALREADY_REPORTED)
        }
        val reported = noteCommandRepository.reportByNoteSeqAndRecipientUserSeq(
            noteSeq = command.noteSeq,
            recipientUserSeq = tlUser.userSeq,
            reportedAt = LocalDateTime.ofInstant(command.reportedAt.truncatedTo(SECONDS), UTC)
        )
        if (reported == 0L) {
            throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
        }
        val noteReport = NoteReportJpaEntity(
            noteSeq = command.noteSeq,
            reporterUserSeq = tlUser.userSeq,
            reasonCode = command.reasonCode,
            detail = command.detail
        )
        noteReportCommandRepository.save(noteReport = noteReport)
    }

    private fun calculateTrashExpiredBefore(now: Instant): LocalDateTime {
        val expiredBefore = NoteRetention.calculateTrashExpiredBefore(now = now)
        return LocalDateTime.ofInstant(expiredBefore.truncatedTo(SECONDS), UTC)
    }
}
