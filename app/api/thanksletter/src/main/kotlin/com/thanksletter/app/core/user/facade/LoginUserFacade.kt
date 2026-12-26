package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.user.TermsCode
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.log.RequestLogAttributes.recordUserSeq
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Component

@Component
class LoginUserFacade(
    private val tokenQueryService: TokenQueryUseCase,
    private val tokenCommandService: TokenCommandUseCase,
    private val userQueryService: UserQueryUseCase
) {

    fun findTermsAgreedUserByAccessToken(accessToken: String?): ThanksLetterUser {
        val loginSession = tokenQueryService.findLoginSessionByAccessToken(accessToken = accessToken)
        val tlUser = loginSession.tlUser
        recordUserSeq(userSeq = tlUser.userSeq)
        if (loginSession.isCurrentTermsAgreed()) {
            return tlUser
        }
        if (!userQueryService.existsAllCurrentTermsAgreementByUserSeq(userSeq = tlUser.userSeq)) {
            throw CommonException.of(
                codeAndMessage = FORBIDDEN,
                detailMessage = "약관에 동의하지 않은 사용자입니다."
            )
        }
        tokenCommandService.updateAgreedTermsVersions(
            tlUser = tlUser,
            agreedTermsVersions = TermsCode.findCurrentVersions()
        )
        return tlUser
    }
}
