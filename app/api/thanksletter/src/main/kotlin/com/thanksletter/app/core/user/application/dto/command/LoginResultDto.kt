package com.thanksletter.app.core.user.application.dto.command

import com.thanksletter.modules.auth.token.ThanksLetterToken

data class LoginResultDto(
    val token: ThanksLetterToken,
    val termsAgreed: Boolean
)
