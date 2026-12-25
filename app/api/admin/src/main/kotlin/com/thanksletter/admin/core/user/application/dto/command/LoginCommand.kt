package com.thanksletter.admin.core.user.application.dto.command

import java.time.Instant

data class LoginCommand(
    val code: String,
    val state: String,
    val stateCookie: String?,
    val requestedAt: Instant
)
