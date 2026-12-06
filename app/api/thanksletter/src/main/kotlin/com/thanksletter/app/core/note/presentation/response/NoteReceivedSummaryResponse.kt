package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.domain.note.NotePreview
import com.thanksletter.domain.note.NoteReadStatus
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteReceivedSummaryResponse(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val preview: String,
    val hasPhoto: Boolean,
    val receivedAt: Instant,
    val status: NoteReadStatus
) {

    companion object {
        fun of(
            note: NoteReceivedSummaryDto,
            now: Instant
        ): NoteReceivedSummaryResponse {
            val receivedAt = note.receivedAt.toInstant(UTC)
            val status = NoteReadStatus.of(
                receivedAt = receivedAt,
                readAt = note.readAt?.toInstant(UTC),
                now = now
            )
            return NoteReceivedSummaryResponse(
                noteSeq = note.noteSeq,
                senderUserSeq = note.senderUserSeq,
                senderNickname = note.senderNickname,
                preview = NotePreview.truncate(contentHead = note.contentHead),
                hasPhoto = note.hasPhoto,
                receivedAt = receivedAt,
                status = status
            )
        }
    }
}
