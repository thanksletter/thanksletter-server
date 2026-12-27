package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.user.application.dto.command.SocialUserDto
import com.thanksletter.app.core.user.exception.UserCodeAndMessage
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.external.oauth.google.GoogleOAuthClient
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.GOOGLE
import com.thanksletter.modules.oauth.google.GoogleOAuthRetryClient
import org.springframework.stereotype.Component

@Component
class GoogleOAuthManager(
    private val googleOAuthClient: GoogleOAuthClient,
    private val googleOAuthRetryClient: GoogleOAuthRetryClient
) {

    fun createAuthorizationUrl(state: String): String {
        return googleOAuthClient.createAuthorizationUrl(state = state)
    }

    fun findSocialUserByCode(code: String): SocialUserDto {
        val googleUser = try {
            val accessToken = googleOAuthRetryClient.findAccessTokenByCode(code = code)
            googleOAuthRetryClient.findUserByAccessToken(accessToken = accessToken)
        } catch (ex: GoogleOAuthException) {
            throw UserTypeException.of(
                codeAndMessage = toUserCodeAndMessage(exception = ex),
                detailMessage = ex.message,
                cause = ex
            )
        }
        val socialAccount = SocialAccount(
            provider = GOOGLE,
            subject = googleUser.id
        )
        val socialProfile = SocialProfile(
            nickname = googleUser.nickname,
            profileImageUrl = googleUser.profileImageUrl,
            email = null,
            gender = null,
            ageRange = null,
            birthday = null,
            birthdayType = null
        )
        return SocialUserDto(
            socialAccount = socialAccount,
            socialProfile = socialProfile
        )
    }

    private fun toUserCodeAndMessage(exception: GoogleOAuthException): UserCodeAndMessage {
        if (exception.isInvalidAuthorizationCode()) {
            return INVALID_SOCIAL_LOGIN_CODE
        }
        return SOCIAL_LOGIN_UNAVAILABLE
    }
}
