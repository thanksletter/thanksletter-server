package com.thanksletter.app.core.note.persistence.dto

import java.time.LocalDateTime

data class NoteTrashSummaryDto(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val recipientUserSeq: Long,
    val recipientNickname: String?,
    val contentHead: String,
    val receivedAt: LocalDateTime,
    val trashedAt: LocalDateTime
)
