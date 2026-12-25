package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserTermsAgreementCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import org.springframework.stereotype.Component

@Component
class UserTermsAgreementFacade(
    private val userCommandService: UserCommandUseCase,
    private val tokenCommandService: TokenCommandUseCase
) {

    @DistributedLock(
        name = "terms-agreement",
        keys = ["userSeq"],
        waitTime = 3,
        leaseTime = 10
    )
    fun agreeTerms(
        tlUser: ThanksLetterUser,
        command: UserTermsAgreementCreateCommand
    ) {
        userCommandService.agreeTerms(
            tlUser = tlUser,
            command = command
        )
    }

    @DistributedLock(
        name = "terms-agreement",
        keys = ["userSeq"],
        waitTime = 3,
        leaseTime = 10
    )
    fun cancelSignUp(tlUser: ThanksLetterUser) {
        userCommandService.cancelSignUp(tlUser = tlUser)
        tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = tlUser.userSeq)
    }
}
