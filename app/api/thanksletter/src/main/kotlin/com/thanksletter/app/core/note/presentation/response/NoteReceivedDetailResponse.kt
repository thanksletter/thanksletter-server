package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteReceivedDetailResponse(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val content: String,
    val signature: String,
    val receivedAt: Instant,
    val readAt: Instant?
) {

    companion object {
        fun from(note: NoteReceivedDetailDto): NoteReceivedDetailResponse {
            return NoteReceivedDetailResponse(
                noteSeq = note.noteSeq,
                senderUserSeq = note.senderUserSeq,
                senderNickname = note.senderNickname,
                content = note.content,
                signature = note.signature,
                receivedAt = note.receivedAt.toInstant(UTC),
                readAt = note.readAt?.toInstant(UTC)
            )
        }
    }
}
