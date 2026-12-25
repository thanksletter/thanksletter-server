package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.application.dto.query.NoteReceivedDetailResultDto
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteReceivedDetailResponse(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val content: String,
    val signature: String,
    val photos: List<NotePhotoResponse>,
    val receivedAt: Instant,
    val readAt: Instant?
) {

    companion object {
        fun from(result: NoteReceivedDetailResultDto): NoteReceivedDetailResponse {
            val note = result.note
            return NoteReceivedDetailResponse(
                noteSeq = note.noteSeq,
                senderUserSeq = note.senderUserSeq,
                senderNickname = note.senderNickname,
                content = note.content,
                signature = note.signature,
                photos = result.photos.map { NotePhotoResponse.from(photo = it) },
                receivedAt = note.receivedAt.toInstant(UTC),
                readAt = note.readAt?.toInstant(UTC)
            )
        }
    }
}
