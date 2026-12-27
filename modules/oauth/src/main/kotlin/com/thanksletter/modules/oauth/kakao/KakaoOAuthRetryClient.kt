package com.thanksletter.modules.oauth.kakao

import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.dto.query.KakaoUserDto
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException.ConnectionFailed
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException.Temporary
import com.thanksletter.modules.oauth.log
import org.springframework.retry.annotation.Backoff
import org.springframework.retry.annotation.Retryable
import org.springframework.stereotype.Component

@Component
class KakaoOAuthRetryClient(
    private val kakaoOAuthClient: KakaoOAuthClient
) {

    companion object {
        private const val MAX_ATTEMPTS = 2
        private const val MIN_DELAY_MILLIS = 100L
        private const val MAX_DELAY_MILLIS = 300L
    }

    @Retryable(
        retryFor = [ConnectionFailed::class],
        maxAttempts = MAX_ATTEMPTS,
        backoff = Backoff(delay = MIN_DELAY_MILLIS, maxDelay = MAX_DELAY_MILLIS)
    )
    fun findAccessTokenByCode(code: String): String {
        return requestKakao { kakaoOAuthClient.findAccessTokenByCode(code = code) }
    }

    @Retryable(
        retryFor = [Temporary::class],
        maxAttempts = MAX_ATTEMPTS,
        backoff = Backoff(delay = MIN_DELAY_MILLIS, maxDelay = MAX_DELAY_MILLIS)
    )
    fun findUserByAccessToken(accessToken: String): KakaoUserDto {
        return requestKakao { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) }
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
            throw ex
        }
    }
}
