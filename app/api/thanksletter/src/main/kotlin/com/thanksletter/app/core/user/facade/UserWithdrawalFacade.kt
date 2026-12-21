package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Component

@Component
class UserWithdrawalFacade(
    private val userCommandService: UserCommandUseCase,
    private val tokenCommandService: TokenCommandUseCase
) {

    fun withdrawUser(tlUser: ThanksLetterUser) {
        userCommandService.withdrawUser(tlUser = tlUser)
        tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = tlUser.userSeq)
    }
}
