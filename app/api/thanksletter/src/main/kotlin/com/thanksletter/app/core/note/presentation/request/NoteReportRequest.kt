package com.thanksletter.app.core.note.presentation.request

import com.thanksletter.domain.note.NoteReportReason

data class NoteReportRequest(
    val reasonCode: NoteReportReason?,
    val detail: String?
)
