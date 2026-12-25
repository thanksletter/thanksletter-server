package com.thanksletter.app.core.note.application.dto.command

import java.time.Instant

data class NotePhotoUploadDto(
    val fileId: String,
    val objectKey: String,
    val uploadUrl: String,
    val expiresAt: Instant
)
