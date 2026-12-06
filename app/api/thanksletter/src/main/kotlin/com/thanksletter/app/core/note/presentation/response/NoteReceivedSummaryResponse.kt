package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.domain.note.NoteReadStatus
import java.time.Instant
import java.time.ZoneOffset.UTC

class NoteReceivedSummaryResponse(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?,
    val preview: String,
    val receivedAt: Instant,
    val status: NoteReadStatus
) {

    companion object {
        private const val PREVIEW_MAX_LENGTH = 40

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
                preview = createPreview(content = note.content),
                receivedAt = receivedAt,
                status = status
            )
        }

        private fun createPreview(content: String): String {
            val codePointCount = content.codePointCount(0, content.length)
            if (codePointCount <= PREVIEW_MAX_LENGTH) {
                return content
            }
            val endIndex = content.offsetByCodePoints(0, PREVIEW_MAX_LENGTH)
            return content.substring(0, endIndex)
        }
    }
}
