package com.thanksletter.app.core.note.application.dto.command

import java.time.Instant

data class NoteGuestNoteCreateCommand(
    val senderUserSeq: Long,
    val recipientUserSeq: Long,
    val content: String,
    val signature: String,
    val sentAt: Instant
)
