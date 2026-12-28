package com.thanksletter.external.oauth.google

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.external.oauth.OAuthClient
import com.thanksletter.external.oauth.google.dto.query.GoogleUserDto
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException
import java.time.Duration

class GoogleOAuthClient(
    clientId: String,
    clientSecret: String,
    redirectUri: String,
    connectTimeout: Duration,
    readTimeout: Duration,
    maxResponseBytes: Int,
    objectMapper: ObjectMapper
) : OAuthClient(
    clientId = clientId,
    clientSecret = clientSecret,
    redirectUri = redirectUri,
    connectTimeout = connectTimeout,
    readTimeout = readTimeout,
    maxResponseBytes = maxResponseBytes,
    objectMapper = objectMapper
) {

    companion object {
        private const val SUBJECT = "sub"
        private const val NAME = "name"
        private const val PICTURE = "picture"
        private const val ERROR = "error"
    }

    override val providerName: String = "구글"

    override val authorizationUri: String = "https://accounts.google.com/o/oauth2/v2/auth"

    override val tokenUri: String = "https://oauth2.googleapis.com/token"

    override val userInfoUri: String = "https://openidconnect.googleapis.com/v1/userinfo"

    override val profileScopes: String = "openid profile"

    override val responseBodyReaderThreadName: String = "google-response-reader"

    override val connectionFailureMessage: String = "구글과 통신하지 못했습니다."

    override val errorResponseMessage: String = "구글이 오류를 응답했습니다."

    fun findUserByAccessToken(accessToken: String): GoogleUserDto {
        val body = findUserInfoByAccessToken(accessToken = accessToken)
        val userId = findText(node = body.path(SUBJECT))
        if (userId.isNullOrBlank()) {
            throw createException(
                message = "구글 사용자 고유 번호가 올바르지 않습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        return GoogleUserDto(
            id = userId,
            nickname = findText(node = body.path(NAME)),
            profileImageUrl = findText(node = body.path(PICTURE))
        )
    }

    override fun createException(
        message: String,
        statusCode: Int?,
        errorCode: String?,
        cause: Throwable?
    ): GoogleOAuthException {
        return GoogleOAuthException.of(
            message = message,
            statusCode = statusCode,
            errorCode = errorCode,
            cause = cause
        )
    }

    override fun findErrorCode(body: JsonNode): String? {
        return findText(node = body.path(ERROR))
    }
}
