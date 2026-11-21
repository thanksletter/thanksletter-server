package com.thanksletter.admin.core.user.external.oauth

import com.thanksletter.admin.core.user.application.dto.SocialUserDto
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.admin.core.user.exception.UserTypeException
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import org.springframework.stereotype.Component

@Component
class KakaoOAuthManager(
    private val kakaoOAuthClient: KakaoOAuthClient
) {

    fun createAuthorizationUrl(state: String): String {
        val authorizationUrl = kakaoOAuthClient.createAuthorizationUrl(state = state)
        return authorizationUrl
    }

    fun findSocialUserByCode(code: String): SocialUserDto {
        val kakaoUser = try {
            val accessToken = kakaoOAuthClient.findAccessTokenByCode(code = code)
            kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken)
        } catch (ex: KakaoOAuthException) {
            throw UserTypeException.of(
                codeAndMessage = toUserCodeAndMessage(exception = ex),
                detailMessage = ex.message,
                cause = ex
            )
        }
        val socialUser = SocialUserDto(
            socialAccount = SocialAccount(
                provider = KAKAO,
                subject = kakaoUser.id
            ),
            socialProfile = SocialProfile(
                nickname = kakaoUser.nickname,
                profileImageUrl = kakaoUser.profileImageUrl,
                email = kakaoUser.email,
                gender = kakaoUser.gender,
                ageRange = kakaoUser.ageRange,
                birthday = kakaoUser.birthday,
                birthdayType = kakaoUser.birthdayType
            )
        )
        return socialUser
    }

    private fun toUserCodeAndMessage(exception: KakaoOAuthException): UserCodeAndMessage {
        if (exception.isInvalidAuthorizationCode()) {
            return INVALID_SOCIAL_LOGIN_CODE
        }
        return SOCIAL_LOGIN_UNAVAILABLE
    }
}
