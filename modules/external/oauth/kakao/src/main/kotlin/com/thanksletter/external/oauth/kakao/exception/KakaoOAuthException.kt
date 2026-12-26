package com.thanksletter.external.oauth.kakao.exception

import java.net.ConnectException
import java.net.http.HttpConnectTimeoutException
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeoutException
import org.springframework.web.client.RestClientException

class KakaoOAuthException(
    override val message: String,
    val statusCode: Int?,
    val errorCode: String?,
    cause: Throwable?
) : RuntimeException(
    message,
    cause
) {

    companion object {
        private const val INVALID_AUTHORIZATION_CODE_ERROR_CODE = "KOE320"
        private const val MIN_SERVER_ERROR_STATUS_CODE = 500
    }

    fun isInvalidAuthorizationCode(): Boolean {
        return errorCode == INVALID_AUTHORIZATION_CODE_ERROR_CODE
    }

    fun isConnectionFailed(): Boolean {
        val connectionFailure = cause?.cause
        return connectionFailure is ConnectException
                || connectionFailure is HttpConnectTimeoutException
    }

    fun isTemporaryFailure(): Boolean {
        if (statusCode != null) {
            return MIN_SERVER_ERROR_STATUS_CODE <= statusCode
        }
        return cause is RestClientException
                || cause is TimeoutException
                || cause is ExecutionException
    }
}
