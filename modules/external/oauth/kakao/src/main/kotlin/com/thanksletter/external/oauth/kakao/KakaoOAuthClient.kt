package com.thanksletter.external.oauth.kakao

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.external.oauth.kakao.dto.KakaoUserDto
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import java.io.IOException
import java.io.InputStream
import java.net.http.HttpClient
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit.MILLISECONDS
import java.util.concurrent.TimeoutException
import org.springframework.http.HttpHeaders.AUTHORIZATION
import org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED
import org.springframework.http.client.ClientHttpResponse
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import org.springframework.web.util.UriComponentsBuilder

class KakaoOAuthClient(
    private val clientId: String,
    private val clientSecret: String,
    private val redirectUri: String,
    connectTimeout: Duration,
    private val readTimeout: Duration,
    private val maxResponseBytes: Int,
    private val objectMapper: ObjectMapper
) {

    companion object {
        private const val AUTHORIZATION_URI = "https://kauth.kakao.com/oauth/authorize"
        private const val TOKEN_URI = "https://kauth.kakao.com/oauth/token"
        private const val USER_INFO_URI = "https://kapi.kakao.com/v2/user/me"
        private const val CLIENT_ID = "client_id"
        private const val CLIENT_SECRET = "client_secret"
        private const val REDIRECT_URI = "redirect_uri"
        private const val RESPONSE_TYPE = "response_type"
        private const val GRANT_TYPE = "grant_type"
        private const val AUTHORIZATION_CODE = "authorization_code"
        private const val CODE = "code"
        private const val STATE = "state"
        private const val SCOPE = "scope"
        private const val PROFILE_NICKNAME = "profile_nickname"
        private const val ACCESS_TOKEN = "access_token"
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
        private const val ERROR_CODE = "error_code"
        private const val BEARER = "Bearer "
        private const val RESPONSE_BODY_READER_THREAD_NAME = "kakao-response-reader"
    }

    private val restClient: RestClient = createRestClient(connectTimeout = connectTimeout)
    private val responseBodyReader: ExecutorService = Executors.newCachedThreadPool { task ->
        Thread(
            task,
            RESPONSE_BODY_READER_THREAD_NAME
        ).apply { isDaemon = true }
    }

    fun createAuthorizationUrl(state: String): String {
        return createAuthorizationUriBuilder(state = state)
            .encode()
            .build()
            .toUriString()
    }

    fun createNicknameConsentUrl(state: String): String {
        return createAuthorizationUriBuilder(state = state)
            .queryParam(
                SCOPE,
                PROFILE_NICKNAME
            )
            .encode()
            .build()
            .toUriString()
    }

    fun findAccessTokenByCode(code: String): String {
        val formData = LinkedMultiValueMap<String, String>()
        formData.add(
            GRANT_TYPE,
            AUTHORIZATION_CODE
        )
        formData.add(
            CLIENT_ID,
            clientId
        )
        formData.add(
            CLIENT_SECRET,
            clientSecret
        )
        formData.add(
            REDIRECT_URI,
            redirectUri
        )
        formData.add(
            CODE,
            code
        )
        val body = request {
            restClient.post()
                .uri(TOKEN_URI)
                .contentType(APPLICATION_FORM_URLENCODED)
                .body(formData)
                .exchange { _, clientResponse -> readBody(clientResponse = clientResponse) }
        }
        val accessToken = body.path(ACCESS_TOKEN).asText()
        if (accessToken.isBlank()) {
            throw KakaoOAuthException(
                message = "카카오 응답에 액세스 토큰이 없습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        return accessToken
    }

    fun findUserByAccessToken(accessToken: String): KakaoUserDto {
        val body = request {
            restClient.get()
                .uri(USER_INFO_URI)
                .header(
                    AUTHORIZATION,
                    BEARER + accessToken
                )
                .exchange { _, clientResponse -> readBody(clientResponse = clientResponse) }
        }
        val userId = body.path(ID)
        if (!userId.isIntegralNumber) {
            throw KakaoOAuthException(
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

    private fun createAuthorizationUriBuilder(state: String): UriComponentsBuilder {
        return UriComponentsBuilder.fromUriString(AUTHORIZATION_URI)
            .queryParam(
                CLIENT_ID,
                clientId
            )
            .queryParam(
                REDIRECT_URI,
                redirectUri
            )
            .queryParam(
                RESPONSE_TYPE,
                CODE
            )
            .queryParam(
                STATE,
                state
            )
    }

    private fun createRestClient(connectTimeout: Duration): RestClient {
        val httpClient = HttpClient.newBuilder()
            .connectTimeout(connectTimeout)
            .build()
        val requestFactory = JdkClientHttpRequestFactory(httpClient)
        requestFactory.setReadTimeout(readTimeout)
        return RestClient.builder()
            .requestFactory(requestFactory)
            .build()
    }

    private fun request(request: () -> JsonNode?): JsonNode {
        val body = try {
            request()
        } catch (ex: RestClientException) {
            throw KakaoOAuthException(
                message = "카카오와 통신하지 못했습니다.",
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        }
        return body ?: throw KakaoOAuthException(
            message = "카카오 응답이 비어 있습니다.",
            statusCode = null,
            errorCode = null,
            cause = null
        )
    }

    private fun readBody(clientResponse: ClientHttpResponse): JsonNode {
        val body = clientResponse.body
        val bytes = readBodyWithinTimeout(
            body = body,
            limitBytes = maxResponseBytes + 1
        )
        if (maxResponseBytes < bytes.size) {
            body.close()
            throw KakaoOAuthException(
                message = "카카오 응답이 허용 크기를 초과했습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        if (!clientResponse.statusCode.is2xxSuccessful) {
            val errorCode = findErrorCode(bytes = bytes)
            val message = if (errorCode == null) "카카오가 오류를 응답했습니다." else "카카오가 오류를 응답했습니다. 카카오 오류 코드: $errorCode"
            throw KakaoOAuthException(
                message = message,
                statusCode = clientResponse.statusCode.value(),
                errorCode = errorCode,
                cause = null
            )
        }
        try {
            return objectMapper.readTree(bytes)
        } catch (ex: IOException) {
            throw KakaoOAuthException(
                message = "카카오 응답을 해석하지 못했습니다.",
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        }
    }

    private fun findText(node: JsonNode): String? {
        if (!node.isTextual) {
            return null
        }
        return node.asText()
    }

    private fun findErrorCode(bytes: ByteArray): String? {
        val errorCode = try {
            objectMapper.readTree(bytes).path(ERROR_CODE).asText()
        } catch (ex: IOException) {
            null
        }
        return errorCode?.ifBlank { null }
    }

    private fun readBodyWithinTimeout(
        body: InputStream,
        limitBytes: Int
    ): ByteArray {
        val reading = CompletableFuture.supplyAsync(
            { body.readNBytes(limitBytes) },
            responseBodyReader
        )
        try {
            return reading.get(
                readTimeout.toMillis(),
                MILLISECONDS
            )
        } catch (ex: TimeoutException) {
            body.close()
            throw KakaoOAuthException(
                message = "카카오 응답을 제한 시간 안에 수신하지 못했습니다.",
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        } catch (ex: ExecutionException) {
            body.close()
            throw KakaoOAuthException(
                message = "카카오 응답을 읽지 못했습니다.",
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        }
    }
}
