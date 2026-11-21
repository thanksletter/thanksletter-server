package com.thanksletter.admin.core.user.application.command

data class LoginCommand(
    val code: String,
    val state: String,
    val stateCookie: String?
)
