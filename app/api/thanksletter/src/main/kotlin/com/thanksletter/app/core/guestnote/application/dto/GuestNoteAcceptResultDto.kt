package com.thanksletter.app.core.guestnote.application.dto

data class GuestNoteAcceptResultDto(
    val noteSeq: Long,
    val senderUserSeq: Long,
    val senderNickname: String?
)
