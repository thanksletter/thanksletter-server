package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.user.application.LoginStateCommandUseCase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.command.LoginCommand
import com.thanksletter.app.core.user.application.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.command.UserCreateCommand
import com.thanksletter.app.core.user.application.dto.AuthorizationDto
import com.thanksletter.app.core.user.application.dto.LoginResultDto
import com.thanksletter.app.core.user.application.dto.SocialUserDto
import com.thanksletter.app.core.user.application.service.LoginStateCommandService.Companion.LOGIN_STATE_EXPIRATION
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.external.oauth.KakaoOAuthManager
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.lock.LockExecutor
import com.thanksletter.modules.lock.exception.LockTypeException
import java.time.Instant
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component

@Component
class LoginFacade(
    private val kakaoOAuthManager: KakaoOAuthManager,
    private val loginStateCommandService: LoginStateCommandUseCase,
    private val userQueryService: UserQueryUseCase,
    private val userCommandService: UserCommandUseCase,
    private val tokenCommandService: TokenCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val SOCIAL_ACCOUNT_LOCK_KEY_PREFIX = "social-account"
        private const val USER_CREATE_MAX_ATTEMPTS = 3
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

    fun login(command: LoginCommand): LoginResultDto {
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
            replaceRandomNickname(
                userSeq = activeUserSeq,
                nickname = socialUser.socialProfile.nickname
            )
        }
        val userSeq = activeUserSeq ?: createUserWithLock(
            socialUser = socialUser,
            createdAt = command.requestedAt
        )
        val token = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = userSeq))
        val termsAgreed = userQueryService.existsAllCurrentTermsAgreementByUserSeq(userSeq = userSeq)
        return LoginResultDto(
            token = token,
            termsAgreed = termsAgreed
        )
    }

    private fun replaceRandomNickname(
        userSeq: Long,
        nickname: String?
    ) {
        if (nickname.isNullOrBlank()) {
            return
        }
        try {
            userCommandService.replaceRandomNickname(
                userSeq = userSeq,
                nickname = nickname
            )
        } catch (_: LockTypeException) {
            return
        }
    }

    private fun createUserWithLock(
        socialUser: SocialUserDto,
        createdAt: Instant
    ): Long {
        val socialAccount = socialUser.socialAccount
        return lockExecutor.executeWithLock(key = createSocialAccountLockKey(socialAccount = socialAccount)) {
            retryOnUidConflict {
                userCommandService.createUserIfAbsent(
                    command = UserCreateCommand(
                        socialAccount = socialAccount,
                        socialProfile = socialUser.socialProfile,
                        createdAt = createdAt
                    )
                )
            }
        }
    }

    private fun <T> retryOnUidConflict(create: () -> T): T {
        var attempt = 1
        while (true) {
            try {
                return create()
            } catch (exception: DataIntegrityViolationException) {
                if (attempt >= USER_CREATE_MAX_ATTEMPTS) {
                    throw exception
                }
                attempt++
            }
        }
    }

    private fun createSocialAccountLockKey(socialAccount: SocialAccount): String {
        return "$SOCIAL_ACCOUNT_LOCK_KEY_PREFIX:${socialAccount.providerCode()}:${socialAccount.subject}"
    }
}
