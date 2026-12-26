package com.thanksletter.admin.core.user.facade

import com.thanksletter.admin.core.user.application.dto.command.SocialUserDto
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.admin.core.user.exception.UserTypeException
import com.thanksletter.admin.log
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.auth.social.SocialAccount
import com.thanksletter.modules.auth.social.SocialProfile
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import org.springframework.retry.annotation.Backoff
import org.springframework.retry.annotation.Retryable
import org.springframework.stereotype.Component

@Component
class KakaoOAuthManager(
    private val kakaoOAuthClient: KakaoOAuthClient
) {

    companion object {
        private const val MAX_ATTEMPTS = 2
        private const val MIN_DELAY_MILLIS = 100L
        private const val MAX_DELAY_MILLIS = 300L
    }

    fun createAuthorizationUrl(state: String): String {
        return kakaoOAuthClient.createAuthorizationUrl(state = state)
    }

    @Retryable(
        retryFor = [UserTypeException::class],
        exceptionExpression = "cause.isConnectionFailed()",
        maxAttempts = MAX_ATTEMPTS,
        backoff = Backoff(delay = MIN_DELAY_MILLIS, maxDelay = MAX_DELAY_MILLIS)
    )
    fun findAccessTokenByCode(code: String): String {
        return requestKakao { kakaoOAuthClient.findAccessTokenByCode(code = code) }
    }

    @Retryable(
        retryFor = [UserTypeException::class],
        exceptionExpression = "cause.isTemporaryFailure()",
        maxAttempts = MAX_ATTEMPTS,
        backoff = Backoff(delay = MIN_DELAY_MILLIS, maxDelay = MAX_DELAY_MILLIS)
    )
    fun findSocialUserByAccessToken(accessToken: String): SocialUserDto {
        val kakaoUser = requestKakao { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) }
        val socialAccount = SocialAccount(
            provider = KAKAO,
            subject = kakaoUser.id
        )
        val socialProfile = SocialProfile(
            nickname = kakaoUser.nickname,
            profileImageUrl = kakaoUser.profileImageUrl,
            email = kakaoUser.email,
            gender = kakaoUser.gender,
            ageRange = kakaoUser.ageRange,
            birthday = kakaoUser.birthday,
            birthdayType = kakaoUser.birthdayType
        )
        return SocialUserDto(
            socialAccount = socialAccount,
            socialProfile = socialProfile
        )
    }

    private fun <T> requestKakao(request: () -> T): T {
        try {
            return request()
        } catch (ex: KakaoOAuthException) {
            log.warn(
                "카카오 요청에 실패했습니다. 상태 코드: {}, 원인: {}",
                ex.statusCode,
                ex.message
            )
            throw UserTypeException.of(
                codeAndMessage = toUserCodeAndMessage(exception = ex),
                detailMessage = ex.message,
                cause = ex
            )
        }
    }

    private fun toUserCodeAndMessage(exception: KakaoOAuthException): UserCodeAndMessage {
        if (exception.isInvalidAuthorizationCode()) {
            return INVALID_SOCIAL_LOGIN_CODE
        }
        return SOCIAL_LOGIN_UNAVAILABLE
    }
}
