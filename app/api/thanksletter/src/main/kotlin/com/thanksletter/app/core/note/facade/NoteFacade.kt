package com.thanksletter.app.core.note.facade

import com.thanksletter.app.core.image.application.FileIdGenerator
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.app.core.image.application.dto.query.ImageUploadDto
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadDto
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.application.dto.query.NoteDraftResultDto
import com.thanksletter.app.core.note.application.dto.query.NotePhotoDto
import com.thanksletter.app.core.note.application.dto.query.NoteReceivedDetailResultDto
import com.thanksletter.app.core.note.application.dto.query.NoteSentDetailResultDto
import com.thanksletter.app.core.note.application.service.NotePhotoUploadLimiter
import com.thanksletter.app.core.note.application.service.NoteSendLimiter
import com.thanksletter.domain.image.ImageType
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NotePhotoPolicy
import com.thanksletter.domain.note.NotePhotoPolicy.UPLOAD_URL_EXPIRATION
import com.thanksletter.domain.note.NotePhotoPolicy.VIEW_URL_EXPIRATION
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class NoteFacade(
    private val noteCommandService: NoteCommandUseCase,
    private val noteQueryService: NoteQueryUseCase,
    private val imageCommandService: ImageCommandUseCase,
    private val imageQueryService: ImageQueryUseCase,
    private val notePhotoUploadLimiter: NotePhotoUploadLimiter,
    private val noteSendLimiter: NoteSendLimiter,
    private val imageFileStorageService: ImageFileStorageUseCase
) {

    fun issueNotePhotoUploads(
        tlUser: ThanksLetterUser,
        commands: List<NotePhotoUploadCommand>,
        issuedAt: Instant
    ): List<NotePhotoUploadDto> {
        notePhotoUploadLimiter.checkAndConsume(
            userSeq = tlUser.userSeq,
            count = commands.size
        )
        val uploads = commands.map {
            val fileId = FileIdGenerator.generate(createdAt = issuedAt)
            val objectKey = NotePhotoPolicy.createObjectKey(
                fileId = fileId,
                contentType = it.contentType
            )
            ImageUploadDto(
                fileId = fileId,
                objectKey = objectKey,
                contentType = it.contentType,
                fileSize = it.fileSize
            )
        }
        imageCommandService.createImageUploads(
            userSeq = tlUser.userSeq,
            commands = uploads.map {
                ImageUploadCreateCommand(
                    fileId = it.fileId,
                    objectKey = it.objectKey,
                    contentType = it.contentType,
                    fileSize = it.fileSize
                )
            }
        )
        val expiresAt = issuedAt.plus(UPLOAD_URL_EXPIRATION)
        return uploads.map {
            val uploadUrl = imageFileStorageService.createUploadUrl(
                upload = it,
                expiration = UPLOAD_URL_EXPIRATION
            )
            NotePhotoUploadDto(
                fileId = it.fileId,
                objectKey = it.objectKey,
                uploadUrl = uploadUrl,
                expiresAt = expiresAt
            )
        }
    }

    fun sendNote(
        tlUser: ThanksLetterUser,
        command: NoteSendCommand
    ): Long {
        noteSendLimiter.checkAndConsume(userSeq = tlUser.userSeq)
        validateUploaded(
            tlUser = tlUser,
            fileIds = command.fileIds
        )
        return noteCommandService.sendNote(
            tlUser = tlUser,
            command = command
        )
    }

    fun saveNoteDraft(
        tlUser: ThanksLetterUser,
        command: NoteDraftSaveCommand
    ) {
        validateUploaded(
            tlUser = tlUser,
            fileIds = command.fileIds,
            reuseDraftPhotos = true
        )
        noteCommandService.saveNoteDraft(
            tlUser = tlUser,
            command = command
        )
    }

    fun findReceivedNoteDetail(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        now: Instant
    ): NoteReceivedDetailResultDto {
        val note = noteQueryService.findReceivedNoteDetailByNoteSeq(
            tlUser = tlUser,
            noteSeq = noteSeq,
            now = now
        )
        val photos = findPhotos(
            imageType = NOTE,
            targetSeq = noteSeq
        )
        return NoteReceivedDetailResultDto(
            note = note,
            photos = photos
        )
    }

    fun findSentNoteDetail(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        now: Instant
    ): NoteSentDetailResultDto {
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = tlUser,
            noteSeq = noteSeq,
            now = now
        )
        val photos = findPhotos(
            imageType = NOTE,
            targetSeq = noteSeq
        )
        return NoteSentDetailResultDto(
            note = note,
            photos = photos
        )
    }

    fun findNoteDraftByDraftId(
        tlUser: ThanksLetterUser,
        draftId: String,
        now: Instant
    ): NoteDraftResultDto {
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = tlUser,
            draftId = draftId,
            now = now
        )
        val photos = findPhotos(
            imageType = NOTE_DRAFT,
            targetSeq = draft.noteDraftSeq
        )
        return NoteDraftResultDto(
            draft = draft,
            photos = photos
        )
    }

    private fun validateUploaded(
        tlUser: ThanksLetterUser,
        fileIds: List<String>,
        reuseDraftPhotos: Boolean = false
    ) {
        if (fileIds.isEmpty()) {
            return
        }
        val uploads = imageQueryService.findUploadsToValidate(
            userSeq = tlUser.userSeq,
            fileIds = fileIds,
            reuseDraftPhotos = reuseDraftPhotos
        )
        imageFileStorageService.validateUploaded(uploads = uploads)
    }

    private fun findPhotos(
        imageType: ImageType,
        targetSeq: Long
    ): List<NotePhotoDto> {
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = imageType,
            targetSeq = targetSeq
        )
        return images.map {
            val url = imageFileStorageService.createViewUrl(
                objectKey = it.objectKey,
                expiration = VIEW_URL_EXPIRATION
            )
            NotePhotoDto(
                fileId = it.fileId,
                url = url
            )
        }
    }
}
