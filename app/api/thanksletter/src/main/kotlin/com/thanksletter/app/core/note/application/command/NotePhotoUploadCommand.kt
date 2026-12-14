package com.thanksletter.app.core.note.application.command

data class NotePhotoUploadCommand(
    val contentType: String,
    val fileSize: Long
)
