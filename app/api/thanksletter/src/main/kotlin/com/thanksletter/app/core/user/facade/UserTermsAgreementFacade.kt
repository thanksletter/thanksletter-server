package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.PersonalRollingPaperCreateCommand
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.command.UserTermsAgreementCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import org.springframework.stereotype.Component

@Component
class UserTermsAgreementFacade(
    private val userCommandService: UserCommandUseCase,
    private val tokenCommandService: TokenCommandUseCase,
    private val rollingPaperCommandService: RollingPaperCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val TERMS_AGREEMENT_LOCK_KEY_PREFIX = "terms-agreement"
        private const val ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX = "rolling-paper-create"
    }

    fun agreeTerms(
        tlUser: ThanksLetterUser,
        command: UserTermsAgreementCreateCommand
    ) {
        lockExecutor.executeWithLock(key = "$TERMS_AGREEMENT_LOCK_KEY_PREFIX:${tlUser.userSeq}") {
            userCommandService.agreeTerms(
                tlUser = tlUser,
                command = command
            )
        }
        lockExecutor.executeWithLock(key = "$ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX:${tlUser.userSeq}") {
            rollingPaperCommandService.createPersonalRollingPaperIfAbsent(
                command = PersonalRollingPaperCreateCommand(userSeq = tlUser.userSeq)
            )
        }
    }

    fun cancelSignUp(tlUser: ThanksLetterUser) {
        lockExecutor.executeWithLock(key = "$TERMS_AGREEMENT_LOCK_KEY_PREFIX:${tlUser.userSeq}") {
            userCommandService.cancelSignUp(tlUser = tlUser)
        }
        tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = tlUser.userSeq)
    }
}
