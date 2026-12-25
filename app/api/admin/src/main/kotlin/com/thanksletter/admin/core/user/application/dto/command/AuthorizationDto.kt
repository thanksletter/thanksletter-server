package com.thanksletter.admin.core.user.application.dto.command

import java.time.Duration

class AuthorizationDto(
    val authorizationUrl: String,
    val state: String,
    val stateExpiration: Duration
)
