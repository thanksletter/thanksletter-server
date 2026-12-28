package com.thanksletter.external.oauth.google.exception

import java.net.ConnectException
import java.net.http.HttpConnectTimeoutException
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeoutException
import org.springframework.web.client.RestClientException

sealed class GoogleOAuthException(
    override val message: String,
    val statusCode: Int?,
    val errorCode: String?,
    cause: Throwable?
) : RuntimeException(
    message,
    cause
) {

    companion object {
        private const val INVALID_AUTHORIZATION_CODE_ERROR_CODE = "invalid_grant"
        private const val MIN_SERVER_ERROR_STATUS_CODE = 500

        fun of(
            message: String,
            statusCode: Int?,
            errorCode: String?,
            cause: Throwable?
        ): GoogleOAuthException {
            return when {
                isConnectionFailed(cause = cause) -> ConnectionFailed(
                    message = message,
                    statusCode = statusCode,
                    errorCode = errorCode,
                    cause = cause
                )
                isTemporaryFailure(
                    statusCode = statusCode,
                    cause = cause
                ) -> Temporary(
                    message = message,
                    statusCode = statusCode,
                    errorCode = errorCode,
                    cause = cause
                )
                else -> RequestFailed(
                    message = message,
                    statusCode = statusCode,
                    errorCode = errorCode,
                    cause = cause
                )
            }
        }

        private fun isConnectionFailed(cause: Throwable?): Boolean {
            val connectionFailure = cause?.cause
            return connectionFailure is ConnectException
                    || connectionFailure is HttpConnectTimeoutException
        }

        private fun isTemporaryFailure(
            statusCode: Int?,
            cause: Throwable?
        ): Boolean {
            if (statusCode != null) {
                return MIN_SERVER_ERROR_STATUS_CODE <= statusCode
            }
            return cause is RestClientException
                    || cause is TimeoutException
                    || cause is ExecutionException
        }
    }

    fun isInvalidAuthorizationCode(): Boolean {
        return errorCode == INVALID_AUTHORIZATION_CODE_ERROR_CODE
    }

    open class Temporary internal constructor(
        message: String,
        statusCode: Int?,
        errorCode: String?,
        cause: Throwable?
    ) : GoogleOAuthException(
        message = message,
        statusCode = statusCode,
        errorCode = errorCode,
        cause = cause
    )

    class ConnectionFailed internal constructor(
        message: String,
        statusCode: Int?,
        errorCode: String?,
        cause: Throwable?
    ) : Temporary(
        message = message,
        statusCode = statusCode,
        errorCode = errorCode,
        cause = cause
    )

    class RequestFailed internal constructor(
        message: String,
        statusCode: Int?,
        errorCode: String?,
        cause: Throwable?
    ) : GoogleOAuthException(
        message = message,
        statusCode = statusCode,
        errorCode = errorCode,
        cause = cause
    )
}
