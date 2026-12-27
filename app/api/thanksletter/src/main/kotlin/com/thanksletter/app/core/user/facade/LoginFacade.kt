package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.user.application.LoginStateCommandUseCase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.AuthorizationDto
import com.thanksletter.app.core.user.application.dto.command.LoginCommand
import com.thanksletter.app.core.user.application.dto.command.LoginResultDto
import com.thanksletter.app.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.SocialUserDto
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.dto.command.UserCreateCommand
import com.thanksletter.app.core.user.application.service.LoginStateCommandService.Companion.LOGIN_STATE_EXPIRATION
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.api.log.RequestLogAttributes.recordUserSeq
import com.thanksletter.modules.auth.social.SocialProvider
import com.thanksletter.modules.auth.social.SocialProvider.GOOGLE
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.modules.lock.exception.LockTypeException
import java.time.Instant
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Component

@Component
class LoginFacade(
    private val googleOAuthManager: GoogleOAuthManager,
    private val kakaoOAuthManager: KakaoOAuthManager,
    private val loginStateCommandService: LoginStateCommandUseCase,
    private val userQueryService: UserQueryUseCase,
    private val userCommandService: UserCommandUseCase,
    private val tokenCommandService: TokenCommandUseCase
) {

    companion object {
        private const val USER_CREATE_MAX_ATTEMPTS = 3
    }

    fun createAuthorization(
        provider: SocialProvider,
        previousState: String?
    ): AuthorizationDto {
        loginStateCommandService.deleteLoginStateByState(state = previousState.orEmpty())
        val state = UUID.randomUUID().toString()
        loginStateCommandService.saveLoginState(state = state)
        return AuthorizationDto(
            authorizationUrl = createAuthorizationUrl(
                provider = provider,
                state = state
            ),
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
        val socialUser = findSocialUserByProviderAndCode(
            provider = command.provider,
            code = command.code
        )
        val activeUserSeq = userQueryService.findActiveUserSeqBySocialAccount(socialAccount = socialUser.socialAccount)
        if (activeUserSeq != null) {
            recordUserSeq(userSeq = activeUserSeq)
            val socialProfileUpdateCommand = SocialProfileUpdateCommand(
                socialAccount = socialUser.socialAccount,
                socialProfile = socialUser.socialProfile
            )
            userCommandService.updateSocialProfile(command = socialProfileUpdateCommand)
            replaceRandomNickname(
                userSeq = activeUserSeq,
                nickname = socialUser.socialProfile.nickname
            )
        }
        val userSeq = activeUserSeq ?: createUser(
            socialUser = socialUser,
            createdAt = command.requestedAt
        )
        val tokenIssueCommand = TokenIssueCommand(userSeq = userSeq)
        val token = tokenCommandService.issueToken(command = tokenIssueCommand)
        if (!userQueryService.existsActiveUserByUserSeq(userSeq = userSeq)) {
            tokenCommandService.deleteAllLoginSessionsByUserSeq(userSeq = userSeq)
            throw UserTypeException.from(codeAndMessage = USER_NOT_FOUND)
        }
        val termsAgreed = userQueryService.existsAllCurrentTermsAgreementByUserSeq(userSeq = userSeq)
        return LoginResultDto(
            token = token,
            termsAgreed = termsAgreed
        )
    }

    private fun createAuthorizationUrl(
        provider: SocialProvider,
        state: String
    ): String {
        return when (provider) {
            GOOGLE -> googleOAuthManager.createAuthorizationUrl(state = state)
            KAKAO -> kakaoOAuthManager.createAuthorizationUrl(state = state)
        }
    }

    private fun findSocialUserByProviderAndCode(
        provider: SocialProvider,
        code: String
    ): SocialUserDto {
        return when (provider) {
            GOOGLE -> googleOAuthManager.findSocialUserByCode(code = code)
            KAKAO -> kakaoOAuthManager.findSocialUserByCode(code = code)
        }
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

    private fun createUser(
        socialUser: SocialUserDto,
        createdAt: Instant
    ): Long {
        val socialAccount = socialUser.socialAccount
        val userSeq = retryOnUidConflict {
            val command = UserCreateCommand(
                socialAccount = socialAccount,
                socialProfile = socialUser.socialProfile,
                createdAt = createdAt
            )
            userCommandService.createUserIfAbsent(command = command)
        }
        recordUserSeq(userSeq = userSeq)
        return userSeq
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
}
