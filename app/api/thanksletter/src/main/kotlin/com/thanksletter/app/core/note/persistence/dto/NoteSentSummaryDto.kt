package com.thanksletter.app.core.note.persistence.dto

import java.time.LocalDateTime

data class NoteSentSummaryDto(
    val noteSeq: Long,
    val recipientUserSeq: Long,
    val recipientNickname: String?,
    val contentHead: String,
    val sentAt: LocalDateTime,
    val readAt: LocalDateTime?
)
