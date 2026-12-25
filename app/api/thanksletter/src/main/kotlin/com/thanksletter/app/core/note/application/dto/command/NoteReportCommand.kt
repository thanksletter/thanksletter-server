package com.thanksletter.app.core.note.application.dto.command

import com.thanksletter.domain.note.NoteReportReason
import java.time.Instant

data class NoteReportCommand(
    val noteSeq: Long,
    val reasonCode: NoteReportReason,
    val detail: String?,
    val reportedAt: Instant
)
