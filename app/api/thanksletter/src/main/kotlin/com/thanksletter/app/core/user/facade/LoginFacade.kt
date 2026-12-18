package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.PersonalRollingPaperCreateCommand
import com.thanksletter.app.core.user.application.LoginStateCommandUseCase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.command.LoginCommand
import com.thanksletter.app.core.user.application.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.command.UserCreateCommand
import com.thanksletter.app.core.user.application.dto.AuthorizationDto
import com.thanksletter.app.core.user.application.dto.SocialUserDto
import com.thanksletter.app.core.user.application.service.LoginStateCommandService.Companion.LOGIN_STATE_EXPIRATION
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.external.oauth.KakaoOAuthManager
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.modules.lock.LockExecutor
import java.util.UUID
import org.springframework.stereotype.Component

@Component
class LoginFacade(
    private val kakaoOAuthManager: KakaoOAuthManager,
    private val loginStateCommandService: LoginStateCommandUseCase,
    private val userQueryService: UserQueryUseCase,
    private val userCommandService: UserCommandUseCase,
    private val tokenCommandService: TokenCommandUseCase,
    private val rollingPaperCommandService: RollingPaperCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val SOCIAL_ACCOUNT_LOCK_KEY_PREFIX = "social-account"
        private const val ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX = "rolling-paper-create"
    }

    fun createAuthorization(): AuthorizationDto {
        val state = UUID.randomUUID().toString()
        loginStateCommandService.saveLoginState(state = state)
        return AuthorizationDto(
            authorizationUrl = kakaoOAuthManager.createAuthorizationUrl(state = state),
            state = state,
            stateExpiration = LOGIN_STATE_EXPIRATION
        )
    }

    fun login(command: LoginCommand): ThanksLetterToken {
        if (command.stateCookie != command.state) {
            throw UserTypeException.from(codeAndMessage = INVALID_LOGIN_STATE)
        }
        if (!loginStateCommandService.deleteLoginStateByState(state = command.state)) {
            throw UserTypeException.from(codeAndMessage = INVALID_LOGIN_STATE)
        }
        val socialUser = kakaoOAuthManager.findSocialUserByCode(code = command.code)
        val activeUserSeq = userQueryService.findActiveUserSeqBySocialAccount(socialAccount = socialUser.socialAccount)
        if (activeUserSeq != null) {
            userCommandService.updateSocialProfile(
                command = SocialProfileUpdateCommand(
                    socialAccount = socialUser.socialAccount,
                    socialProfile = socialUser.socialProfile
                )
            )
        }
        val userSeq = activeUserSeq ?: signUp(socialUser = socialUser)
        return tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = userSeq))
    }

    private fun signUp(socialUser: SocialUserDto): Long {
        val userSeq = createUserWithLock(socialUser = socialUser)
        createPersonalRollingPaperWithLock(userSeq = userSeq)
        return userSeq
    }

    private fun createUserWithLock(socialUser: SocialUserDto): Long {
        val socialAccount = socialUser.socialAccount
        return lockExecutor.executeWithLock(key = createSocialAccountLockKey(socialAccount = socialAccount)) {
            userCommandService.createUserIfAbsent(
                command = UserCreateCommand(
                    socialAccount = socialAccount,
                    socialProfile = socialUser.socialProfile
                )
            )
        }
    }

    private fun createPersonalRollingPaperWithLock(userSeq: Long) {
        lockExecutor.executeWithLock(key = "$ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX:$userSeq") {
            rollingPaperCommandService.createPersonalRollingPaperIfAbsent(
                command = PersonalRollingPaperCreateCommand(userSeq = userSeq)
            )
        }
    }

    private fun createSocialAccountLockKey(socialAccount: SocialAccount): String {
        return "$SOCIAL_ACCOUNT_LOCK_KEY_PREFIX:${socialAccount.providerCode()}:${socialAccount.subject}"
    }
}
