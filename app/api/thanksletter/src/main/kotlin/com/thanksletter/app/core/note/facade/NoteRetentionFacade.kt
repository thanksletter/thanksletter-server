package com.thanksletter.app.core.note.facade

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.note.application.NoteRetentionCommandUseCase
import com.thanksletter.app.core.note.application.dto.NoteRetentionResultDto
import com.thanksletter.domain.image.ImageUploadRetention
import com.thanksletter.domain.note.NoteRetention
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class NoteRetentionFacade(
    private val noteRetentionCommandService: NoteRetentionCommandUseCase,
    private val imageCommandService: ImageCommandUseCase,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase
) {

    companion object {
        const val BATCH_SIZE = 500
    }

    fun deleteExpiredNotes(now: Instant): NoteRetentionResultDto {
        val trashNoteCount = repeatBatches {
            noteRetentionCommandService.deleteExpiredTrashNotes(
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
        val unattachedPhotoCount = repeatBatches { deleteUnattachedPhotos(now = now) }
        return NoteRetentionResultDto(
            trashNoteCount = trashNoteCount,
            noteDraftCount = noteDraftCount,
            sentNoteCount = sentNoteCount,
            unattachedPhotoCount = unattachedPhotoCount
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

    private fun deleteUnattachedPhotos(now: Instant): Int {
        val uploads = imageQueryService.findUnattachedImageUploads(
            createdBefore = ImageUploadRetention.calculateUnattachedExpiredBefore(now = now),
            size = BATCH_SIZE
        )
        if (uploads.isEmpty()) {
            return 0
        }
        imageFileStorageService.deleteFiles(objectKeys = uploads.map { it.objectKey })
        imageCommandService.deleteImageUploadsBySeqs(imageUploadSeqs = uploads.map { it.imageUploadSeq })
        return uploads.size
    }
}
