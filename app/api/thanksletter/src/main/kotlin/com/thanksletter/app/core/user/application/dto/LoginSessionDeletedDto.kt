package com.thanksletter.app.core.user.application.dto

data class LoginSessionDeletedDto(
    val userSeq: Long,
    val sessionId: String
)
