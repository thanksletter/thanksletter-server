package com.thanksletter.app.core.note.application

import java.time.Instant

interface NoteRetentionCommandUseCase {
    fun deleteExpiredTrashNotes(
        trashedBefore: Instant,
        deletedAt: Instant,
        size: Int
    ): Int

    fun deleteExpiredSentTrashNotes(
        trashedBefore: Instant,
        deletedAt: Instant,
        size: Int
    ): Int

    fun deleteExpiredNoteDrafts(
        savedBefore: Instant,
        size: Int
    ): Int

    fun deleteExpiredSentNotes(
        sentBefore: Instant,
        size: Int
    ): Int
}
