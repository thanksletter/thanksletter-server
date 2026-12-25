package com.thanksletter.app.core.note.application.dto.command

import java.time.Instant

data class NotePermanentDeleteCommand(
    val noteSeqs: List<Long>,
    val deletedAt: Instant
)
