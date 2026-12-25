package com.thanksletter.app.core.guestnote.presentation.response

import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import java.time.Instant

class GuestNoteSendResponse(
    val guestNoteSeq: Long,
    val linkToken: String,
    val expiresAt: Instant
) {

    companion object {
        fun from(result: GuestNoteSendResultDto): GuestNoteSendResponse {
            return GuestNoteSendResponse(
                guestNoteSeq = result.guestNoteSeq,
                linkToken = result.linkToken,
                expiresAt = result.expiresAt
            )
        }
    }
}
