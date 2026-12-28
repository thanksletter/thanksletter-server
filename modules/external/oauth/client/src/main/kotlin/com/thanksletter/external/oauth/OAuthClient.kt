package com.thanksletter.external.oauth

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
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

abstract class OAuthClient(
    private val clientId: String,
    private val clientSecret: String,
    private val redirectUri: String,
    connectTimeout: Duration,
    private val readTimeout: Duration,
    private val maxResponseBytes: Int,
    private val objectMapper: ObjectMapper
) {

    companion object {
        private const val CLIENT_ID = "client_id"
        private const val CLIENT_SECRET = "client_secret"
        private const val REDIRECT_URI = "redirect_uri"
        private const val RESPONSE_TYPE = "response_type"
        private const val GRANT_TYPE = "grant_type"
        private const val AUTHORIZATION_CODE = "authorization_code"
        private const val CODE = "code"
        private const val STATE = "state"
        private const val SCOPE = "scope"
        private const val ACCESS_TOKEN = "access_token"
        private const val BEARER = "Bearer "
    }

    protected abstract val providerName: String

    protected abstract val authorizationUri: String

    protected abstract val tokenUri: String

    protected abstract val userInfoUri: String

    protected abstract val profileScopes: String

    protected abstract val responseBodyReaderThreadName: String

    protected abstract val connectionFailureMessage: String

    protected abstract val errorResponseMessage: String

    private val restClient: RestClient = createRestClient(connectTimeout = connectTimeout)
    private val responseBodyReader: ExecutorService = Executors.newCachedThreadPool { task ->
        Thread(
            task,
            responseBodyReaderThreadName
        ).apply { isDaemon = true }
    }

    fun createAuthorizationUrl(state: String): String {
        return UriComponentsBuilder.fromUriString(authorizationUri)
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
            .queryParam(
                SCOPE,
                profileScopes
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
                .uri(tokenUri)
                .contentType(APPLICATION_FORM_URLENCODED)
                .body(formData)
                .exchange { _, clientResponse -> readBody(clientResponse = clientResponse) }
        }
        val accessToken = findText(node = body.path(ACCESS_TOKEN))
        if (accessToken.isNullOrBlank()) {
            throw createException(
                message = "$providerName 응답에 액세스 토큰이 없습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        return accessToken
    }

    protected fun findUserInfoByAccessToken(accessToken: String): JsonNode {
        return request {
            restClient.get()
                .uri(userInfoUri)
                .header(
                    AUTHORIZATION,
                    BEARER + accessToken
                )
                .exchange { _, clientResponse -> readBody(clientResponse = clientResponse) }
        }
    }

    protected abstract fun createException(
        message: String,
        statusCode: Int?,
        errorCode: String?,
        cause: Throwable?
    ): RuntimeException

    protected abstract fun findErrorCode(body: JsonNode): String?

    protected fun findText(node: JsonNode): String? {
        if (!node.isTextual) {
            return null
        }
        return node.asText()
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
            throw createException(
                message = connectionFailureMessage,
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        }
        return body ?: throw createException(
            message = "$providerName 응답이 비어 있습니다.",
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
            throw createException(
                message = "$providerName 응답이 허용 크기를 초과했습니다.",
                statusCode = null,
                errorCode = null,
                cause = null
            )
        }
        if (!clientResponse.statusCode.is2xxSuccessful) {
            throw createErrorResponseException(
                statusCode = clientResponse.statusCode.value(),
                bytes = bytes
            )
        }
        try {
            return objectMapper.readTree(bytes)
        } catch (ex: IOException) {
            throw createException(
                message = "$providerName 응답을 해석하지 못했습니다.",
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        }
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
            throw createException(
                message = "$providerName 응답을 제한 시간 안에 수신하지 못했습니다.",
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        } catch (ex: ExecutionException) {
            body.close()
            throw createException(
                message = "$providerName 응답을 읽지 못했습니다.",
                statusCode = null,
                errorCode = null,
                cause = ex
            )
        }
    }

    private fun createErrorResponseException(
        statusCode: Int,
        bytes: ByteArray
    ): RuntimeException {
        val errorCode = findErrorCode(bytes = bytes)
        val message = if (errorCode == null) {
            errorResponseMessage
        } else {
            "$errorResponseMessage $providerName 오류 코드: $errorCode"
        }
        return createException(
            message = message,
            statusCode = statusCode,
            errorCode = errorCode,
            cause = null
        )
    }

    private fun findErrorCode(bytes: ByteArray): String? {
        val body = try {
            objectMapper.readTree(bytes)
        } catch (ex: IOException) {
            return null
        }
        return findErrorCode(body = body)
    }
}
