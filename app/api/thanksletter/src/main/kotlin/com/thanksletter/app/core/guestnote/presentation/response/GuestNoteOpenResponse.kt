package com.thanksletter.app.core.guestnote.presentation.response

import com.thanksletter.app.core.guestnote.application.dto.query.GuestNoteOpenResultDto
import com.thanksletter.app.core.note.presentation.response.NotePhotoResponse
import java.time.Instant

class GuestNoteOpenResponse(
    val senderNickname: String?,
    val content: String,
    val signature: String,
    val photos: List<NotePhotoResponse>,
    val sentAt: Instant,
    val expiresAt: Instant
) {

    companion object {
        fun from(result: GuestNoteOpenResultDto): GuestNoteOpenResponse {
            return GuestNoteOpenResponse(
                senderNickname = result.senderNickname,
                content = result.content,
                signature = result.signature,
                photos = result.photos.map { NotePhotoResponse.from(photo = it) },
                sentAt = result.sentAt,
                expiresAt = result.expiresAt
            )
        }
    }
}
