package com.thanksletter.app.core.guestnote.persistence.dto

import java.time.LocalDateTime

data class GuestNoteOpenDto(
    val guestNoteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val content: String,
    val signature: String,
    val passwordHash: String?,
    val failedAttemptCount: Int,
    val lockedUntil: LocalDateTime?,
    val sentAt: LocalDateTime,
    val expiresAt: LocalDateTime,
    val acceptedNoteSeq: Long?
)
