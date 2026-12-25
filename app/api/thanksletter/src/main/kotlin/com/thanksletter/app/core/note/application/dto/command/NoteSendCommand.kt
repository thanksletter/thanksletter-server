package com.thanksletter.app.core.note.application.dto.command

data class NoteSendCommand(
    val recipientUserSeq: Long,
    val content: String,
    val signature: String,
    val fileIds: List<String>,
    val draftId: String? = null
)
