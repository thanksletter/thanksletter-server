package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.modules.auth.token.ThanksLetterToken

interface TokenCommandUseCase {
    fun issueToken(command: TokenIssueCommand): ThanksLetterToken

    fun reissueToken(refreshToken: String?): ThanksLetterToken

    fun deleteLoginSessionByRefreshToken(refreshToken: String?)

    fun deleteAllLoginSessionsByUserSeq(userSeq: Long)
}
