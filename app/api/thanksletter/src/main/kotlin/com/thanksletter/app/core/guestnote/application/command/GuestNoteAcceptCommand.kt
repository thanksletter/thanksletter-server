package com.thanksletter.app.core.guestnote.application.command

import java.time.Instant

data class GuestNoteAcceptCommand(
    val linkToken: String,
    val password: String?,
    val acceptedAt: Instant
)
