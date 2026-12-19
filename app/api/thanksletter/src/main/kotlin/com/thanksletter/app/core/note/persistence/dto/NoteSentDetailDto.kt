package com.thanksletter.app.core.note.persistence.dto

import java.time.LocalDateTime

data class NoteSentDetailDto(
    val noteSeq: Long,
    val recipientUserSeq: Long,
    val recipientNickname: String?,
    val content: String,
    val signature: String,
    val sentAt: LocalDateTime,
    val readAt: LocalDateTime?
)
