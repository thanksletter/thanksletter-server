package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NoteDraftPolicy
import com.thanksletter.domain.note.NoteRetention
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.note.repository.NoteDraftCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteDraftQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NoteDraftCommandService(
    private val noteDraftCommandRepository: NoteDraftCommandRepository,
    private val noteDraftQueryRepository: NoteDraftQueryRepository,
    private val imageCommandService: ImageCommandUseCase,
    private val noteValidator: NoteValidator
) : NoteDraftCommandUseCase {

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
        noteValidator.validateDraftOwner(tlUser = tlUser)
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
        noteValidator.validateUnsentDraft(
            tlUser = tlUser,
            draftId = command.draftId
        )
        command.recipientUserSeq?.let {
            noteValidator.validateRecipient(
                tlUser = tlUser,
                recipientUserSeq = it
            )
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
}
