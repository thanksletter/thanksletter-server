package com.thanksletter.app.core.note.presentation.request

data class NotePhotoUploadRequest(
    val contentType: String?,
    val fileSize: Long?
)
