package com.thanksletter.app.core.guestnote.persistence.dto

import java.time.LocalDateTime

data class GuestNoteTransferDto(
    val guestNoteSeq: Long,
    val senderUserSeq: Long,
    val content: String,
    val signature: String,
    val sentAt: LocalDateTime,
    val acceptedUserSeq: Long?,
    val acceptedNoteSeq: Long?
) {

    fun isAccepted(): Boolean {
        return acceptedUserSeq != null
    }

    fun isAcceptedBy(userSeq: Long): Boolean {
        return acceptedUserSeq == userSeq
    }

    fun isSentBy(userSeq: Long): Boolean {
        return senderUserSeq == userSeq
    }
}
