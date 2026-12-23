package com.thanksletter.app.core.guestnote.application.command

import java.time.Instant

data class GuestNoteSendCommand(
    val content: String,
    val signature: String,
    val password: String?,
    val fileIds: List<String>,
    val sentAt: Instant,
    val draftId: String? = null
)
