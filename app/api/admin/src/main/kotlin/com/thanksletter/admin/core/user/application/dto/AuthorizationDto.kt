package com.thanksletter.admin.core.user.application.dto

import java.time.Duration

class AuthorizationDto(
    val authorizationUrl: String,
    val state: String,
    val stateExpiration: Duration
)
