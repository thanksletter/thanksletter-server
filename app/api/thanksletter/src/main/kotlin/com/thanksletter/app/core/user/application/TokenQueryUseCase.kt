package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.dto.query.LoginSessionDto
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface TokenQueryUseCase {
    fun findLoginUserByAccessToken(accessToken: String?): ThanksLetterUser

    fun findLoginSessionByAccessToken(accessToken: String?): LoginSessionDto

    fun validateLoginSession(
        userSeq: Long,
        sessionId: String
    )
}
