package com.thanksletter.app.core.guestnote.application.dto.command

import java.time.Instant

data class GuestNoteTransferCommand(
    val guestNoteSeq: Long,
    val senderUserSeq: Long,
    val verifiedPasswordHash: String?,
    val acceptedAt: Instant
)
