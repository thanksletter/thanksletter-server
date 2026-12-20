package com.thanksletter.app.core.note.persistence.dto

import java.time.LocalDateTime

data class NoteDraftSummaryDto(
    val draftId: String,
    val recipientUserSeq: Long?,
    val recipientNickname: String?,
    val contentHead: String,
    val savedAt: LocalDateTime
)
