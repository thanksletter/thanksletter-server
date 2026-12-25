package com.thanksletter.app.core.note.application.dto.command

data class NotePhotoUploadCommand(
    val contentType: String,
    val fileSize: Long
)
