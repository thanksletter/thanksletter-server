package com.thanksletter.app.core.note.application.dto.command

import java.time.Instant

data class NoteRemoveCommand(
    val noteSeqs: List<Long>,
    val trashedAt: Instant
)
