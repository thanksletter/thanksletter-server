package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.application.dto.query.NoteSentDetailResultDto
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteSentDetailResponse(
    val noteSeq: Long,
    val recipientUserSeq: Long,
    val recipientNickname: String?,
    val content: String,
    val signature: String,
    val photos: List<NotePhotoResponse>,
    val sentAt: Instant,
    val readAt: Instant?
) {

    companion object {
        fun from(result: NoteSentDetailResultDto): NoteSentDetailResponse {
            val note = result.note
            return NoteSentDetailResponse(
                noteSeq = note.noteSeq,
                recipientUserSeq = note.recipientUserSeq,
                recipientNickname = note.recipientNickname,
                content = note.content,
                signature = note.signature,
                photos = result.photos.map { NotePhotoResponse.from(photo = it) },
                sentAt = note.sentAt.toInstant(UTC),
                readAt = note.readAt?.toInstant(UTC)
            )
        }
    }
}
