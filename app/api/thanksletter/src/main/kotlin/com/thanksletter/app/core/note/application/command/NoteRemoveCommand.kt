package com.thanksletter.app.core.note.application.command

import java.time.Instant

data class NoteRemoveCommand(
    val noteSeqs: List<Long>,
    val trashedAt: Instant
)
