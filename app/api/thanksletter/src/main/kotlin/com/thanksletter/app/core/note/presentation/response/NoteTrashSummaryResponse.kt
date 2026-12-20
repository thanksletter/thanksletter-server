package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import com.thanksletter.domain.note.NotePreview
import com.thanksletter.domain.note.NoteRetention
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteTrashSummaryResponse(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val recipientUserSeq: Long,
    val recipientNickname: String?,
    val sent: Boolean,
    val preview: String,
    val receivedAt: Instant,
    val trashedAt: Instant,
    val permanentDeleteAt: Instant
) {

    companion object {
        fun of(
            note: NoteTrashSummaryDto,
            userSeq: Long
        ): NoteTrashSummaryResponse {
            val trashedAt = note.trashedAt.toInstant(UTC)
            return NoteTrashSummaryResponse(
                noteSeq = note.noteSeq,
                senderUserSeq = note.senderUserSeq,
                senderNickname = note.senderNickname,
                recipientUserSeq = note.recipientUserSeq,
                recipientNickname = note.recipientNickname,
                sent = note.senderUserSeq == userSeq,
                preview = NotePreview.truncate(contentHead = note.contentHead),
                receivedAt = note.receivedAt.toInstant(UTC),
                trashedAt = trashedAt,
                permanentDeleteAt = NoteRetention.calculateTrashExpiresAt(trashedAt = trashedAt)
            )
        }
    }
}
