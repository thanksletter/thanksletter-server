package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteDraftResponse(
    val draftId: String,
    val recipientUserSeq: Long?,
    val recipientNickname: String?,
    val content: String,
    val signature: String?,
    val savedAt: Instant
) {

    companion object {
        fun from(draft: NoteDraftDto): NoteDraftResponse {
            return NoteDraftResponse(
                draftId = draft.draftId,
                recipientUserSeq = draft.recipientUserSeq,
                recipientNickname = draft.recipientNickname,
                content = draft.content,
                signature = draft.signature,
                savedAt = draft.savedAt.toInstant(UTC)
            )
        }
    }
}
