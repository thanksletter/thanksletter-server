package com.thanksletter.modules.oauth.google

import com.thanksletter.external.oauth.google.GoogleOAuthClient
import com.thanksletter.external.oauth.google.dto.query.GoogleUserDto
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException.ConnectionFailed
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException.Temporary
import com.thanksletter.modules.oauth.log
import org.springframework.retry.annotation.Backoff
import org.springframework.retry.annotation.Retryable

open class GoogleOAuthRetryClient(
    private val googleOAuthClient: GoogleOAuthClient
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
    open fun findAccessTokenByCode(code: String): String {
        return requestGoogle { googleOAuthClient.findAccessTokenByCode(code = code) }
    }

    @Retryable(
        retryFor = [Temporary::class],
        maxAttempts = MAX_ATTEMPTS,
        backoff = Backoff(delay = MIN_DELAY_MILLIS, maxDelay = MAX_DELAY_MILLIS)
    )
    open fun findUserByAccessToken(accessToken: String): GoogleUserDto {
        return requestGoogle { googleOAuthClient.findUserByAccessToken(accessToken = accessToken) }
    }

    private fun <T> requestGoogle(request: () -> T): T {
        try {
            return request()
        } catch (ex: GoogleOAuthException) {
            log.warn(
                "구글 요청에 실패했습니다. 상태 코드: {}, 원인: {}",
                ex.statusCode,
                ex.message
            )
            throw ex
        }
    }
}
