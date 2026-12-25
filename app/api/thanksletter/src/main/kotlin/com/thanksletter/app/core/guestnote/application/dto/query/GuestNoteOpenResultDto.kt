package com.thanksletter.app.core.guestnote.application.dto.query

import com.thanksletter.app.core.note.application.dto.query.NotePhotoDto
import java.time.Instant

data class GuestNoteOpenResultDto(
    val senderNickname: String?,
    val content: String,
    val signature: String,
    val photos: List<NotePhotoDto>,
    val sentAt: Instant,
    val expiresAt: Instant
)
