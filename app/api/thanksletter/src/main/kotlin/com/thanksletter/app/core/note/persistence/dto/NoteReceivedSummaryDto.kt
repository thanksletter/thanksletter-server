package com.thanksletter.app.core.note.persistence.dto

import java.time.LocalDateTime

data class NoteReceivedSummaryDto(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val contentHead: String,
    val hasPhoto: Boolean,
    val receivedAt: LocalDateTime,
    val readAt: LocalDateTime?
)
