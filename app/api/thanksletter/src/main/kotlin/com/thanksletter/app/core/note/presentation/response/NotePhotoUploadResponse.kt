package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadDto
import java.time.Instant

class NotePhotoUploadResponse(
    val fileId: String,
    val objectKey: String,
    val uploadUrl: String,
    val expiresAt: Instant
) {

    companion object {
        fun from(upload: NotePhotoUploadDto): NotePhotoUploadResponse {
            return NotePhotoUploadResponse(
                fileId = upload.fileId,
                objectKey = upload.objectKey,
                uploadUrl = upload.uploadUrl,
                expiresAt = upload.expiresAt
            )
        }
    }
}
