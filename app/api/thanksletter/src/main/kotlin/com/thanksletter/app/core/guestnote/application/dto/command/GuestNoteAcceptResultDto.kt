package com.thanksletter.app.core.guestnote.application.dto.command

data class GuestNoteAcceptResultDto(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?
)
