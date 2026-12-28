package com.thanksletter.external.oauth.kakao

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.external.oauth.OAuthClient
import com.thanksletter.external.oauth.kakao.dto.query.KakaoUserDto
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import java.time.Duration

class KakaoOAuthClient(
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
        private const val ID = "id"
        private const val KAKAO_ACCOUNT = "kakao_account"
        private const val PROFILE = "profile"
        private const val NICKNAME = "nickname"
        private const val PROFILE_IMAGE_URL = "profile_image_url"
        private const val EMAIL = "email"
        private const val GENDER = "gender"
        private const val AGE_RANGE = "age_range"
        private const val BIRTHDAY = "birthday"
        private const val BIRTHDAY_TYPE = "birthday_type"
        private const val TOKEN_ERROR_CODE = "error_code"
        private const val USER_INFO_ERROR_CODE = "code"
    }

    override val providerName: String = "카카오"

    override val authorizationUri: String = "https://kauth.kakao.com/oauth/authorize"

    override val tokenUri: String = "https://kauth.kakao.com/oauth/token"

    override val userInfoUri: String = "https://kapi.kakao.com/v2/user/me"

    override val profileScopes: String = "profile_nickname,profile_image"

    override val responseBodyReaderThreadName: String = "kakao-response-reader"

    override val connectionFailureMessage: String = "카카오와 통신하지 못했습니다."

    override val errorResponseMessage: String = "카카오가 오류를 응답했습니다."

    fun findUserByAccessToken(accessToken: String): KakaoUserDto {
        val body = findUserInfoByAccessToken(accessToken = accessToken)
        val userId = body.path(ID)
        if (!userId.isIntegralNumber) {
            throw createException(
                message = "카카오 사용자 고유 번호가 올바르지 않습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        val account = body.path(KAKAO_ACCOUNT)
        val profile = account.path(PROFILE)
        return KakaoUserDto(
            id = userId.asText(),
            nickname = findText(node = profile.path(NICKNAME)),
            profileImageUrl = findText(node = profile.path(PROFILE_IMAGE_URL)),
            email = findText(node = account.path(EMAIL)),
            gender = findText(node = account.path(GENDER)),
            ageRange = findText(node = account.path(AGE_RANGE)),
            birthday = findText(node = account.path(BIRTHDAY)),
            birthdayType = findText(node = account.path(BIRTHDAY_TYPE))
        )
    }

    override fun createException(
        message: String,
        statusCode: Int?,
        errorCode: String?,
        cause: Throwable?
    ): KakaoOAuthException {
        return KakaoOAuthException.of(
            message = message,
            statusCode = statusCode,
            errorCode = errorCode,
            cause = cause
        )
    }

    override fun findErrorCode(body: JsonNode): String? {
        return body.path(TOKEN_ERROR_CODE).asText()
            .ifBlank { body.path(USER_INFO_ERROR_CODE).asText() }
            .ifBlank { null }
    }
}
