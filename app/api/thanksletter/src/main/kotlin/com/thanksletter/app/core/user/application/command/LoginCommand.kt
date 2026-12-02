package com.thanksletter.app.core.user.application.command

data class LoginCommand(
    val code: String,
    val state: String,
    val stateCookie: String?
)
