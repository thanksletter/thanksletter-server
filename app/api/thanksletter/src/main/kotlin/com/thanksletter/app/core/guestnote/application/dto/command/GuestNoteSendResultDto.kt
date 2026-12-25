package com.thanksletter.app.core.guestnote.application.dto.command

import java.time.Instant

data class GuestNoteSendResultDto(
    val guestNoteSeq: Long,
    val linkToken: String,
    val expiresAt: Instant
)
