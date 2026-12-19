package com.thanksletter.app.core.guestnote.application

import java.time.Instant

interface GuestNoteRetentionCommandUseCase {
    fun deleteExpiredUnacceptedGuestNotes(
        expiredBefore: Instant,
        size: Int
    ): Int

    fun deleteExpiredAcceptedGuestNotes(
        expiredBefore: Instant,
        size: Int
    ): Int
}
