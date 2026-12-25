package com.thanksletter.app.core.guestnote.presentation.response

import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptResultDto

class GuestNoteAcceptResponse(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?
) {

    companion object {
        fun from(result: GuestNoteAcceptResultDto): GuestNoteAcceptResponse {
            return GuestNoteAcceptResponse(
                noteSeq = result.noteSeq,
                senderUserSeq = result.senderUserSeq,
                senderNickname = result.senderNickname
            )
        }
    }
}
