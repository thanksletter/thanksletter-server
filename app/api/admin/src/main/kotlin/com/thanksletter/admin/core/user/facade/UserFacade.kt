package com.thanksletter.admin.core.user.facade

import com.thanksletter.admin.core.user.application.dto.command.AuthorizationDto
import com.thanksletter.admin.core.user.application.dto.command.LoginCommand
import com.thanksletter.admin.core.user.application.dto.command.SocialProfileUpdateCommand
import com.thanksletter.admin.core.user.application.dto.command.SocialUserDto
import com.thanksletter.admin.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.admin.core.user.application.dto.command.UserCreateCommand
import com.thanksletter.admin.core.user.application.service.LoginStateCommandService
import com.thanksletter.admin.core.user.application.service.LoginStateCommandService.Companion.LOGIN_STATE_EXPIRATION
import com.thanksletter.admin.core.user.application.service.TokenCommandService
import com.thanksletter.admin.core.user.application.service.UserCommandService
import com.thanksletter.admin.core.user.application.service.UserQueryService
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_LOGIN_STATE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.WITHDRAWN_USER
import com.thanksletter.admin.core.user.exception.UserTypeException
import com.thanksletter.modules.auth.token.ThanksLetterToken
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
    private val tokenCommandService: TokenCommandService
) {

    companion object {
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
        val kakaoAccessToken = kakaoOAuthManager.findAccessTokenByCode(code = command.code)
        val socialUser = kakaoOAuthManager.findSocialUserByAccessToken(accessToken = kakaoAccessToken)
        val activeUserSeq = userQueryService.findActiveUserSeqBySocialAccount(socialAccount = socialUser.socialAccount)
        if (activeUserSeq != null) {
            val socialProfileUpdateCommand = SocialProfileUpdateCommand(
                socialAccount = socialUser.socialAccount,
                socialProfile = socialUser.socialProfile
            )
            userCommandService.updateSocialProfile(command = socialProfileUpdateCommand)
        }
        val userSeq = activeUserSeq ?: registerUser(
            socialUser = socialUser,
            createdAt = command.requestedAt
        )
        val tokenIssueCommand = TokenIssueCommand(userSeq = userSeq)
        return tokenCommandService.issueToken(command = tokenIssueCommand)
    }

    private fun registerUser(
        socialUser: SocialUserDto,
        createdAt: Instant
    ): Long {
        if (userQueryService.existsDeletedUserBySocialAccount(socialAccount = socialUser.socialAccount)) {
            throw UserTypeException.from(codeAndMessage = WITHDRAWN_USER)
        }
        return createUser(
            socialUser = socialUser,
            createdAt = createdAt
        )
    }

    private fun createUser(
        socialUser: SocialUserDto,
        createdAt: Instant
    ): Long {
        return retryOnUidConflict {
            val command = UserCreateCommand(
                socialAccount = socialUser.socialAccount,
                socialProfile = socialUser.socialProfile,
                createdAt = createdAt
            )
            userCommandService.createUserIfAbsent(command = command)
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
}
