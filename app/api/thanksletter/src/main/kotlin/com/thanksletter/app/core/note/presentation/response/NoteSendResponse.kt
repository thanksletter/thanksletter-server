package com.thanksletter.app.core.note.presentation.response

class NoteSendResponse(
    val noteSeq: Long
) {

    companion object {
        fun from(noteSeq: Long): NoteSendResponse {
            return NoteSendResponse(noteSeq = noteSeq)
        }
    }
}
