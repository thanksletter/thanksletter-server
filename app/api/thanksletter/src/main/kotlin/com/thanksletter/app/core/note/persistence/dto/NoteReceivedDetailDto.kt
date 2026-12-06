package com.thanksletter.app.core.note.persistence.dto

import java.time.LocalDateTime

data class NoteReceivedDetailDto(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val content: String,
    val signature: String,
    val receivedAt: LocalDateTime,
    val readAt: LocalDateTime?
)
