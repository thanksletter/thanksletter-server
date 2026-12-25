package com.thanksletter.app.core.guestnote.application.dto.command

import java.time.Instant

data class GuestNoteOpenCommand(
    val linkToken: String,
    val password: String?,
    val openedAt: Instant
)
