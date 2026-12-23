package com.thanksletter.app.core.guestnote.persistence.dto

import java.time.LocalDateTime

data class GuestNoteSentSummaryDto(
    val guestNoteSeq: Long,
    val linkToken: String,
    val contentHead: String,
    val sentAt: LocalDateTime,
    val expiresAt: LocalDateTime
)
