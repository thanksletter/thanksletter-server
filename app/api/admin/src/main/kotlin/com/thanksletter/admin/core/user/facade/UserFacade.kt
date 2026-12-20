package com.thanksletter.admin.core.user.facade

import com.thanksletter.admin.core.user.application.command.LoginCommand
import com.thanksletter.admin.core.user.application.command.SocialProfileUpdateCommand
import com.thanksletter.admin.core.user.application.command.TokenIssueCommand
import com.thanksletter.admin.core.user.application.command.UserCreateCommand
import com.thanksletter.admin.core.user.application.dto.AuthorizationDto
import com.thanksletter.admin.core.user.application.dto.SocialUserDto
import com.thanksletter.admin.core.user.application.service.LoginStateCommandService
import com.thanksletter.admin.core.user.application.service.LoginStateCommandService.Companion.LOGIN_STATE_EXPIRATION
import com.thanksletter.admin.core.user.application.service.TokenCommandService
import com.thanksletter.admin.core.user.application.service.UserCommandService
import com.thanksletter.admin.core.user.application.service.UserQueryService
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.WITHDRAWN_USER
import com.thanksletter.admin.core.user.exception.UserTypeException
import com.thanksletter.admin.core.user.external.oauth.KakaoOAuthManager
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.token.ThanksLetterToken
import com.thanksletter.modules.lock.LockExecutor
import java.time.Instant
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component

@Component
class UserFacade(
    private val kakaoOAuthManager: KakaoOAuthManager,
    private val loginStateCommandService: LoginStateCommandService,
    private val userQueryService: UserQueryService,
    private val userCommandService: UserCommandService,
    private val tokenCommandService: TokenCommandService,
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
        val userSeq = activeUserSeq ?: registerUser(
            socialUser = socialUser,
            createdAt = command.requestedAt
        )
        return tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = userSeq))
    }

    private fun registerUser(
        socialUser: SocialUserDto,
        createdAt: Instant
    ): Long {
        if (userQueryService.existsDeletedUserBySocialAccount(socialAccount = socialUser.socialAccount)) {
            throw UserTypeException.from(codeAndMessage = WITHDRAWN_USER)
        }
        return createUserWithLock(
            socialUser = socialUser,
            createdAt = createdAt
        )
    }

    private fun createUserWithLock(
        socialUser: SocialUserDto,
        createdAt: Instant
    ): Long {
        val socialAccount = socialUser.socialAccount
        return lockExecutor.executeWithLock(key = createSocialAccountLockKey(socialAccount = socialAccount)) {
            retryOnUidConflict {
                userQueryService.findActiveUserSeqBySocialAccount(socialAccount = socialAccount)
                    ?: userCommandService.createUser(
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
