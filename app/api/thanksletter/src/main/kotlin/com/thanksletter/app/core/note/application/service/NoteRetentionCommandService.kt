package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.note.application.NoteRetentionCommandUseCase
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.modules.lock.DistributedLock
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
    @DistributedLock(
        name = "note-retention",
        keys = ["'trash'"],
        leaseTime = 60
    )
    override fun deleteExpiredTrashNotes(
        trashedBefore: Instant,
        deletedAt: Instant,
        size: Int
    ): Int {
        val noteSeqs = noteQueryRepository.findSeqsTrashedBefore(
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
    @DistributedLock(
        name = "note-retention",
        keys = ["'sent-trash'"],
        leaseTime = 60
    )
    override fun deleteExpiredSentTrashNotes(
        trashedBefore: Instant,
        deletedAt: Instant,
        size: Int
    ): Int {
        val noteSeqs = noteQueryRepository.findSeqsSenderTrashedBefore(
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
    @DistributedLock(
        name = "note-retention",
        keys = ["'draft'"],
        leaseTime = 60
    )
    override fun deleteExpiredNoteDrafts(
        savedBefore: Instant,
        size: Int
    ): Int {
        val noteDraftSeqs = noteDraftQueryRepository.findSeqsSavedBefore(
            savedBefore = toLocalDateTime(instant = savedBefore),
            size = size
        )
        if (noteDraftSeqs.isEmpty()) {
            return 0
        }
        noteDraftCommandRepository.deleteBySeqsAndSavedBefore(
            noteDraftSeqs = noteDraftSeqs,
            savedBefore = toLocalDateTime(instant = savedBefore)
        )
        val deletedSeqs = noteDraftSeqs - noteDraftQueryRepository.findSeqsBySeqs(noteDraftSeqs = noteDraftSeqs).toSet()
        if (deletedSeqs.isNotEmpty()) {
            imageCommandService.deleteImagesByImageTypeAndTargetSeqs(
                imageType = NOTE_DRAFT,
                targetSeqs = deletedSeqs
            )
        }
        return deletedSeqs.size
    }

    @Transactional(isolation = READ_COMMITTED)
    @DistributedLock(
        name = "note-retention",
        keys = ["'sent'"],
        leaseTime = 60
    )
    override fun deleteExpiredSentNotes(
        sentBefore: Instant,
        size: Int
    ): Int {
        val createdBefore = toLocalDateTime(instant = sentBefore)
        val unreportedSeqs = noteQueryRepository.findUnreportedSeqsCreatedBefore(
            createdBefore = createdBefore,
            size = size
        )
        val reportResolvedSeqs = if (unreportedSeqs.size < size) {
            noteQueryRepository.findReportResolvedSeqsCreatedBefore(
                createdBefore = createdBefore,
                size = size - unreportedSeqs.size
            )
        } else {
            emptyList()
        }
        val noteSeqs = unreportedSeqs + reportResolvedSeqs
        if (noteSeqs.isEmpty()) {
            return 0
        }
        if (unreportedSeqs.isNotEmpty()) {
            noteCommandRepository.deleteUnreportedBySeqs(noteSeqs = unreportedSeqs)
        }
        if (reportResolvedSeqs.isNotEmpty()) {
            noteCommandRepository.deleteBySeqs(noteSeqs = reportResolvedSeqs)
        }
        val deletedSeqs = noteSeqs - noteQueryRepository.findSeqsBySeqs(noteSeqs = noteSeqs).toSet()
        if (deletedSeqs.isNotEmpty()) {
            imageCommandService.deleteImagesByImageTypeAndTargetSeqs(
                imageType = NOTE,
                targetSeqs = deletedSeqs
            )
        }
        return deletedSeqs.size
    }

    private fun toLocalDateTime(instant: Instant): LocalDateTime {
        return LocalDateTime.ofInstant(instant.truncatedTo(MICROS), UTC)
    }
}
