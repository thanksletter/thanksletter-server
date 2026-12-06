package com.thanksletter.app.core.note.persistence.dto

import java.time.LocalDateTime

data class NoteDraftDto(
    val recipientUserSeq: Long?,
    val recipientNickname: String?,
    val content: String,
    val signature: String?,
    val savedAt: LocalDateTime
)
