package com.thanksletter.app.core.guestnote.application.command

import java.time.Instant

data class GuestNotePasswordFailureCommand(
    val guestNoteSeq: Long,
    val failedAt: Instant
)
