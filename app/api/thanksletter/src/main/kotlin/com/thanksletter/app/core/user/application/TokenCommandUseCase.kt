package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface TokenCommandUseCase {
    fun issueToken(command: TokenIssueCommand): ThanksLetterToken

    fun reissueToken(refreshToken: String?): ThanksLetterToken

    fun deleteLoginSession(tlUser: ThanksLetterUser)
}
