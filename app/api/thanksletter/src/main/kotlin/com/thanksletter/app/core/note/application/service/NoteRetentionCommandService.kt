package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.note.application.NoteRetentionCommandUseCase
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteDraftCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteDraftQueryRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.MICROS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Isolation.READ_COMMITTED
import org.springframework.transaction.annotation.Transactional

@Service
class NoteRetentionCommandService(
    private val noteQueryRepository: NoteQueryRepository,
    private val noteCommandRepository: NoteCommandRepository,
    private val noteDraftQueryRepository: NoteDraftQueryRepository,
    private val noteDraftCommandRepository: NoteDraftCommandRepository,
    private val imageCommandService: ImageCommandUseCase
) : NoteRetentionCommandUseCase {

    @Transactional(isolation = READ_COMMITTED)
    override fun deleteExpiredTrashNotes(
        trashedBefore: Instant,
        deletedAt: Instant,
        size: Int
    ): Int {
        val noteSeqs = noteQueryRepository.findSeqsTrashedBeforeForUpdate(
            trashedBefore = toLocalDateTime(instant = trashedBefore),
            size = size
        )
        if (noteSeqs.isEmpty()) {
            return 0
        }
        return noteCommandRepository.updateRecipientDeletedAtBySeqs(
            noteSeqs = noteSeqs,
            trashedBefore = toLocalDateTime(instant = trashedBefore),
            deletedAt = toLocalDateTime(instant = deletedAt)
        ).toInt()
    }

    @Transactional(isolation = READ_COMMITTED)
    override fun deleteExpiredSentTrashNotes(
        trashedBefore: Instant,
        deletedAt: Instant,
        size: Int
    ): Int {
        val noteSeqs = noteQueryRepository.findSeqsSenderTrashedBeforeForUpdate(
            trashedBefore = toLocalDateTime(instant = trashedBefore),
            size = size
        )
        if (noteSeqs.isEmpty()) {
            return 0
        }
        return noteCommandRepository.updateSenderDeletedAtBySeqs(
            noteSeqs = noteSeqs,
            trashedBefore = toLocalDateTime(instant = trashedBefore),
            deletedAt = toLocalDateTime(instant = deletedAt)
        ).toInt()
    }

    @Transactional(isolation = READ_COMMITTED)
    override fun deleteExpiredNoteDrafts(
        savedBefore: Instant,
        size: Int
    ): Int {
        val noteDraftSeqs = noteDraftQueryRepository.findSeqsSavedBeforeForUpdate(
            savedBefore = toLocalDateTime(instant = savedBefore),
            size = size
        )
        if (noteDraftSeqs.isEmpty()) {
            return 0
        }
        imageCommandService.deleteImagesByImageTypeAndTargetSeqs(
            imageType = NOTE_DRAFT,
            targetSeqs = noteDraftSeqs
        )
        return noteDraftCommandRepository.deleteBySeqs(noteDraftSeqs = noteDraftSeqs).toInt()
    }

    @Transactional(isolation = READ_COMMITTED)
    override fun deleteExpiredSentNotes(
        sentBefore: Instant,
        size: Int
    ): Int {
        val noteSeqs = noteQueryRepository.findSeqsCreatedBeforeForUpdate(
            createdBefore = toLocalDateTime(instant = sentBefore),
            size = size
        )
        if (noteSeqs.isEmpty()) {
            return 0
        }
        imageCommandService.deleteImagesByImageTypeAndTargetSeqs(
            imageType = NOTE,
            targetSeqs = noteSeqs
        )
        return noteCommandRepository.deleteBySeqs(noteSeqs = noteSeqs).toInt()
    }

    private fun toLocalDateTime(instant: Instant): LocalDateTime {
        return LocalDateTime.ofInstant(instant.truncatedTo(MICROS), UTC)
    }
}
