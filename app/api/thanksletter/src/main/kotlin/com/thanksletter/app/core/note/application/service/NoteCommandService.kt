package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_REPORTED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_SENT
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.app.core.user.application.service.UserRowLockFallback
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NoteDraftPolicy
import com.thanksletter.domain.note.NoteRetention
import com.thanksletter.domain.note.NoteSeqs
import com.thanksletter.domain.notification.NotificationType.NOTE_RECEIVED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity
import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteDraftCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteDraftQueryRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteQueryRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteReportCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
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
    private val noteDraftCommandRepository: NoteDraftCommandRepository,
    private val userQueryRepository: UserQueryRepository,
    private val noteDraftQueryRepository: NoteDraftQueryRepository,
    private val noteReportCommandRepository: NoteReportCommandRepository,
    private val friendQueryService: FriendQueryUseCase,
    private val imageCommandService: ImageCommandUseCase,
    private val notificationCommandService: NotificationCommandUseCase
) : NoteCommandUseCase {

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3,
        fallback = UserRowLockFallback::class
    )
    override fun sendNote(
        tlUser: ThanksLetterUser,
        command: NoteSendCommand
    ): Long {
        val senderUserSeq = tlUser.userSeq
        val recipientUserSeq = command.recipientUserSeq
        command.draftId?.let { validateUnsentDraft(userSeq = senderUserSeq, draftId = it) }
        validateRecipient(senderUserSeq = senderUserSeq, recipientUserSeq = recipientUserSeq)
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
            noteDraftQueryRepository.findSeqByUserSeqAndDraftId(userSeq = senderUserSeq, draftId = it)
        }?.let {
            imageCommandService.deleteImagesByImageTypeAndTargetSeq(
                imageType = NOTE_DRAFT,
                targetSeq = it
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
        command.draftId?.let {
            noteDraftCommandRepository.deleteByUserSeqAndDraftId(userSeq = senderUserSeq, draftId = it)
        }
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

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun deleteNoteDraft(
        tlUser: ThanksLetterUser,
        draftId: String
    ) {
        val userSeq = tlUser.userSeq
        validateDraftOwner(userSeq = userSeq)
        val noteDraftSeq = noteDraftQueryRepository.findSeqByUserSeqAndDraftId(
            userSeq = userSeq,
            draftId = draftId
        ) ?: return
        imageCommandService.deleteImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = noteDraftSeq
        )
        noteDraftCommandRepository.deleteBySeqs(noteDraftSeqs = listOf(noteDraftSeq))
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun saveNoteDraft(
        tlUser: ThanksLetterUser,
        command: NoteDraftSaveCommand
    ) {
        validateUnsentDraft(userSeq = tlUser.userSeq, draftId = command.draftId)
        command.recipientUserSeq?.let {
            validateRecipient(senderUserSeq = tlUser.userSeq, recipientUserSeq = it)
        }
        validateDraftLimit(
            userSeq = tlUser.userSeq,
            draftId = command.draftId,
            savedAt = command.savedAt
        )
        noteDraftCommandRepository.upsertByUserSeqAndDraftId(
            draftId = command.draftId,
            userSeq = tlUser.userSeq,
            recipientUserSeq = command.recipientUserSeq,
            content = command.content,
            signature = command.signature,
            savedAt = LocalDateTime.ofInstant(command.savedAt.truncatedTo(SECONDS), UTC)
        )
        val noteDraftSeq = noteDraftQueryRepository.findSeqByUserSeqAndDraftId(
            userSeq = tlUser.userSeq,
            draftId = command.draftId
        )!!
        imageCommandService.deleteImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = noteDraftSeq
        )
        val imageAttachCommand = ImageAttachCommand(
            imageType = NOTE_DRAFT,
            targetSeq = noteDraftSeq,
            fileIds = command.fileIds
        )
        imageCommandService.attachImages(
            userSeq = tlUser.userSeq,
            command = imageAttachCommand
        )
    }

    private fun calculateTrashExpiredBefore(now: Instant): LocalDateTime {
        val expiredBefore = NoteRetention.calculateTrashExpiredBefore(now = now)
        return LocalDateTime.ofInstant(expiredBefore.truncatedTo(SECONDS), UTC)
    }

    private fun validateUnsentDraft(
        userSeq: Long,
        draftId: String
    ) {
        validateDraftOwner(userSeq = userSeq)
        if (noteQueryRepository.existsBySenderUserSeqAndDraftId(senderUserSeq = userSeq, draftId = draftId)) {
            throw NoteTypeException.from(codeAndMessage = NOTE_ALREADY_SENT)
        }
    }

    private fun validateDraftLimit(
        userSeq: Long,
        draftId: String,
        savedAt: Instant
    ) {
        val expiredBefore = NoteRetention.calculateDraftExpiredBefore(now = savedAt)
        val savedAfter = LocalDateTime.ofInstant(expiredBefore.truncatedTo(SECONDS), UTC)
        val savedDraft = noteDraftQueryRepository.existsByUserSeqAndDraftIdAndSavedAfter(
            userSeq = userSeq,
            draftId = draftId,
            savedAfter = savedAfter
        )
        if (savedDraft) {
            return
        }
        val savedCount = noteDraftQueryRepository.countByUserSeqAndSavedAfter(
            userSeq = userSeq,
            savedAfter = savedAfter
        )
        if (NoteDraftPolicy.isSaveLimitReached(savedCount = savedCount)) {
            throw NoteTypeException.from(codeAndMessage = NOTE_DRAFT_LIMIT_EXCEEDED)
        }
    }

    private fun validateDraftOwner(userSeq: Long) {
        if (!userQueryRepository.existsActiveByUserSeq(userSeq = userSeq)) {
            throw CommonException.of(codeAndMessage = FORBIDDEN, detailMessage = "쪽지를 작성할 수 없습니다.")
        }
    }

    private fun validateRecipient(
        senderUserSeq: Long,
        recipientUserSeq: Long
    ) {
        if (senderUserSeq == recipientUserSeq) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "자기 자신에게 쪽지를 보낼 수 없습니다."
            )
        }
        val friend = friendQueryService.existsActiveFriendBySourceAndTarget(
            source = senderUserSeq,
            target = recipientUserSeq
        )
        if (!friend) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "친구에게만 쪽지를 보낼 수 있습니다."
            )
        }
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
}
