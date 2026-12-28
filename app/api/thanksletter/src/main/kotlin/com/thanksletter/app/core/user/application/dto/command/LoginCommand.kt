package com.thanksletter.app.core.user.application.dto.command

import com.thanksletter.modules.auth.social.SocialProvider
import java.time.Instant

data class LoginCommand(
    val provider: SocialProvider,
    val code: String,
    val state: String,
    val stateCookie: String?,
    val requestedAt: Instant
)
