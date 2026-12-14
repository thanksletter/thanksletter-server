package com.thanksletter.app.core.note.application.command

import java.time.Instant

data class NoteRestoreCommand(
    val noteSeqs: List<Long>,
    val restoredAt: Instant
)
