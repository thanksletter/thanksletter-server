package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.application.dto.query.NoteDraftResultDto
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteDraftResponse(
    val draftId: String,
    val recipientUserSeq: Long?,
    val recipientNickname: String?,
    val content: String,
    val signature: String?,
    val photos: List<NotePhotoResponse>,
    val savedAt: Instant
) {

    companion object {
        fun from(result: NoteDraftResultDto): NoteDraftResponse {
            val draft = result.draft
            return NoteDraftResponse(
                draftId = draft.draftId,
                recipientUserSeq = draft.recipientUserSeq,
                recipientNickname = draft.recipientNickname,
                content = draft.content,
                signature = draft.signature,
                photos = result.photos.map { NotePhotoResponse.from(photo = it) },
                savedAt = draft.savedAt.toInstant(UTC)
            )
        }
    }
}
