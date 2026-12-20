package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.persistence.dto.NoteDraftSummaryDto
import com.thanksletter.domain.note.NotePreview
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteDraftSummaryResponse(
    val draftId: String,
    val recipientUserSeq: Long?,
    val recipientNickname: String?,
    val preview: String,
    val savedAt: Instant
) {

    companion object {
        fun from(draft: NoteDraftSummaryDto): NoteDraftSummaryResponse {
            return NoteDraftSummaryResponse(
                draftId = draft.draftId,
                recipientUserSeq = draft.recipientUserSeq,
                recipientNickname = draft.recipientNickname,
                preview = NotePreview.truncate(contentHead = draft.contentHead),
                savedAt = draft.savedAt.toInstant(UTC)
            )
        }
    }
}
