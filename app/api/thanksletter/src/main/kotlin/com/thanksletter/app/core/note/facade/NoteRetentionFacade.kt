package com.thanksletter.app.core.note.facade

import com.thanksletter.app.core.guestnote.application.GuestNoteRetentionCommandUseCase
import com.thanksletter.app.core.note.application.NoteRetentionCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteRetentionResultDto
import com.thanksletter.domain.note.NoteRetention
import com.thanksletter.modules.lock.DistributedLock
import java.time.Instant
import java.util.concurrent.TimeUnit.MINUTES
import org.springframework.stereotype.Component

@Component
class NoteRetentionFacade(
    private val noteRetentionCommandService: NoteRetentionCommandUseCase,
    private val guestNoteRetentionCommandService: GuestNoteRetentionCommandUseCase
) {

    companion object {
        const val BATCH_SIZE = 500
    }

    @DistributedLock(
        name = "note-retention",
        fixedKey = "all",
        leaseTime = 30,
        timeUnit = MINUTES
    )
    fun deleteExpiredNotes(now: Instant): NoteRetentionResultDto {
        val receivedTrashNoteCount = repeatBatches {
            noteRetentionCommandService.deleteExpiredTrashNotes(
                trashedBefore = NoteRetention.calculateTrashExpiredBefore(now = now),
                deletedAt = now,
                size = BATCH_SIZE
            )
        }
        val sentTrashNoteCount = repeatBatches {
            noteRetentionCommandService.deleteExpiredSentTrashNotes(
                trashedBefore = NoteRetention.calculateTrashExpiredBefore(now = now),
                deletedAt = now,
                size = BATCH_SIZE
            )
        }
        val noteDraftCount = repeatBatches {
            noteRetentionCommandService.deleteExpiredNoteDrafts(
                savedBefore = NoteRetention.calculateDraftExpiredBefore(now = now),
                size = BATCH_SIZE
            )
        }
        val sentNoteCount = repeatBatches {
            noteRetentionCommandService.deleteExpiredSentNotes(
                sentBefore = NoteRetention.calculateSentExpiredBefore(now = now),
                size = BATCH_SIZE
            )
        }
        val unacceptedGuestNoteCount = repeatBatches {
            guestNoteRetentionCommandService.deleteExpiredUnacceptedGuestNotes(
                expiredBefore = now,
                size = BATCH_SIZE
            )
        }
        val acceptedGuestNoteCount = repeatBatches {
            guestNoteRetentionCommandService.deleteExpiredAcceptedGuestNotes(
                expiredBefore = now,
                size = BATCH_SIZE
            )
        }
        return NoteRetentionResultDto(
            trashNoteCount = receivedTrashNoteCount + sentTrashNoteCount,
            noteDraftCount = noteDraftCount,
            sentNoteCount = sentNoteCount,
            unacceptedGuestNoteCount = unacceptedGuestNoteCount,
            acceptedGuestNoteCount = acceptedGuestNoteCount
        )
    }

    private fun repeatBatches(batch: () -> Int): Int {
        var totalCount = 0
        do {
            val count = batch()
            totalCount += count
        } while (count == BATCH_SIZE)
        return totalCount
    }
}
