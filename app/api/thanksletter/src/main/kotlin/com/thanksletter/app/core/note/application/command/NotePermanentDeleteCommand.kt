package com.thanksletter.app.core.note.application.command

import java.time.Instant

data class NotePermanentDeleteCommand(
    val noteSeqs: List<Long>,
    val deletedAt: Instant
)
