package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.domain.note.NotePreview
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteSentSummaryResponse(
    val noteSeq: Long,
    val recipientUserSeq: Long,
    val recipientNickname: String?,
    val preview: String,
    val sentAt: Instant,
    val readAt: Instant?
) {

    companion object {
        fun from(note: NoteSentSummaryDto): NoteSentSummaryResponse {
            return NoteSentSummaryResponse(
                noteSeq = note.noteSeq,
                recipientUserSeq = note.recipientUserSeq,
                recipientNickname = note.recipientNickname,
                preview = NotePreview.truncate(contentHead = note.contentHead),
                sentAt = note.sentAt.toInstant(UTC),
                readAt = note.readAt?.toInstant(UTC)
            )
        }
    }
}
