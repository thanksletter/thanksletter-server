package com.thanksletter.app.core.note.application.dto.command

import java.time.Instant

data class NoteRestoreCommand(
    val noteSeqs: List<Long>,
    val restoredAt: Instant
)
