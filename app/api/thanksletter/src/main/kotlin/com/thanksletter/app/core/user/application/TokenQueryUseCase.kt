package com.thanksletter.app.core.user.application

import com.thanksletter.modules.auth.user.ThanksLetterUser

interface TokenQueryUseCase {
    fun findLoginUserByAccessToken(accessToken: String?): ThanksLetterUser

    fun validateLoginSession(
        userSeq: Long,
        sessionId: String
    )
}
