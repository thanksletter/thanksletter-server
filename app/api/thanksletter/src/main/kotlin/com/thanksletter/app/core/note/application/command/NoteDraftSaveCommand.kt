package com.thanksletter.app.core.note.application.command

import java.time.Instant

data class NoteDraftSaveCommand(
    val recipientUserSeq: Long?,
    val content: String,
    val signature: String?,
    val fileIds: List<String>,
    val savedAt: Instant,
    val draftId: String
)
