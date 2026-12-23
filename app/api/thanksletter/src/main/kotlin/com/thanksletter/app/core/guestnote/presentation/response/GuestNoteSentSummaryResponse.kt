package com.thanksletter.app.core.guestnote.presentation.response

import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteSentSummaryDto
import com.thanksletter.domain.note.NotePreview
import java.time.Instant
import java.time.ZoneOffset.UTC

class GuestNoteSentSummaryResponse(
    val guestNoteSeq: Long,
    val linkToken: String,
    val preview: String,
    val sentAt: Instant,
    val expiresAt: Instant
) {

    companion object {
        fun from(guestNote: GuestNoteSentSummaryDto): GuestNoteSentSummaryResponse {
            return GuestNoteSentSummaryResponse(
                guestNoteSeq = guestNote.guestNoteSeq,
                linkToken = guestNote.linkToken,
                preview = NotePreview.truncate(contentHead = guestNote.contentHead),
                sentAt = guestNote.sentAt.toInstant(UTC),
                expiresAt = guestNote.expiresAt.toInstant(UTC)
            )
        }
    }
}
