package com.thanksletter.app.core.user.application

import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface TokenCommandUseCase {
    fun issueToken(command: TokenIssueCommand): ThanksLetterToken

    fun reissueToken(refreshToken: String?): ThanksLetterToken

    fun deleteLoginSessionByRefreshToken(refreshToken: String?)

    fun deleteAllLoginSessionsByUserSeq(userSeq: Long)

    fun updateAgreedTermsVersions(
        tlUser: ThanksLetterUser,
        agreedTermsVersions: String
    )
}
