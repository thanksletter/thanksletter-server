package com.thanksletter.app.core.user.application.dto.command

data class LoginSessionDeletedDto(
    val userSeq: Long,
    val sessionId: String
)
