package com.thanksletter.app.test.user.unittest

import com.fasterxml.jackson.databind.ObjectMapper
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException.ConnectionFailed
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException.RequestFailed
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException.Temporary
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldNotBeInstanceOf
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpConnectTimeoutException
import java.time.Duration
import java.util.concurrent.Executors
import org.springframework.http.client.support.HttpRequestWrapper
import org.springframework.test.util.ReflectionTestUtils
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.util.UriComponentsBuilder

class KakaoOAuthClientUnitTest : DescribeSpec(body = {
    val kakaoOAuthClient = KakaoOAuthClient(
        clientId = "client-id",
        clientSecret = "client-secret",
        redirectUri = "https://www.thanksletter.com/login/callback",
        connectTimeout = Duration.ofSeconds(1),
        readTimeout = Duration.ofSeconds(1),
        maxResponseBytes = 1_024,
        objectMapper = ObjectMapper()
    )

    describe(name = "카카오 로그인 주소 생성") {
        context(name = "로그인 주소를 생성하면") {
            it(name = "닉네임과 프로필 사진 동의항목을 요청한다.") {
                val authorizationUrl = kakaoOAuthClient.createAuthorizationUrl(state = "state")

                val queryParams = UriComponentsBuilder.fromUriString(authorizationUrl).build().queryParams
                queryParams.getFirst("scope") shouldBe "profile_nickname,profile_image"
            }
        }
    }

    describe(name = "카카오 요청 실패 분류") {
        lateinit var server: HttpServer
        lateinit var client: KakaoOAuthClient

        fun respond(
            exchange: HttpExchange,
            statusCode: Int,
            body: String
        ) {
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(statusCode, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        beforeEach {
            server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
            server.executor = Executors.newCachedThreadPool { task -> Thread(task).apply { isDaemon = true } }
            server.start()
            val serverUri = URI.create("http://${server.address.hostString}:${server.address.port}")
            client = KakaoOAuthClient(
                clientId = "client-id",
                clientSecret = "client-secret",
                redirectUri = "https://www.thanksletter.com/login/callback",
                connectTimeout = Duration.ofSeconds(1),
                readTimeout = Duration.ofSeconds(1),
                maxResponseBytes = 1_024,
                objectMapper = ObjectMapper()
            )
            val restClient = ReflectionTestUtils.getField(client, "restClient") as RestClient
            val localRestClient = restClient.mutate()
                .requestInterceptor { request, body, execution ->
                    val localRequest = object : HttpRequestWrapper(request) {
                        override fun getURI(): URI {
                            return serverUri
                        }
                    }
                    execution.execute(localRequest, body)
                }
                .build()
            ReflectionTestUtils.setField(client, "restClient", localRestClient)
        }

        afterEach {
            server.stop(0)
        }

        context(name = "카카오가 연결을 거부하면") {
            it(name = "토큰 발급과 사용자 정보 조회 모두 재시도 대상으로 분류한다.") {
                server.stop(0)

                val tokenFailure = shouldThrow<KakaoOAuthException> { client.findAccessTokenByCode(code = "login-code") }
                val userFailure = shouldThrow<KakaoOAuthException> { client.findUserByAccessToken(accessToken = "access-token") }

                assertSoftly {
                    tokenFailure.shouldBeInstanceOf<ConnectionFailed>()
                    userFailure.shouldBeInstanceOf<Temporary>()
                }
            }
        }

        context(name = "카카오와 연결하는 시간이 제한 시간을 초과하면") {
            it(name = "토큰 발급과 사용자 정보 조회 모두 재시도 대상으로 분류한다.") {
                val connectTimeout = HttpConnectTimeoutException("connect timeout")
                val failure = KakaoOAuthException.of(
                    message = "connect timeout",
                    statusCode = null,
                    errorCode = null,
                    cause = ResourceAccessException("connect timeout", connectTimeout)
                )

                assertSoftly {
                    failure.shouldBeInstanceOf<ConnectionFailed>()
                    failure.shouldBeInstanceOf<Temporary>()
                }
            }
        }

        listOf<Triple<String, Int?, (HttpExchange) -> Unit>>(
            Triple("응답 시간이 제한 시간을 초과하면", null) { exchange ->
                Thread.sleep(2_000)
                exchange.close()
            },
            Triple("응답 없이 연결이 종료되면", null) { exchange -> exchange.close() },
            Triple("응답 본문을 수신하는 중에 연결이 종료되면", null) { exchange ->
                exchange.sendResponseHeaders(200, 100)
                exchange.responseBody.write(1)
                exchange.responseBody.flush()
                exchange.close()
            },
            Triple("응답 본문을 제한 시간 안에 수신하지 못하면", null) { exchange ->
                exchange.sendResponseHeaders(200, 100)
                exchange.responseBody.write(1)
                exchange.responseBody.flush()
                Thread.sleep(2_000)
                exchange.close()
            },
            Triple("카카오 내부 오류(-1)를 응답받으면", 400) { exchange ->
                respond(exchange = exchange, statusCode = 400, body = """{"code":-1}""")
            },
            Triple("카카오 내부 시간 초과 오류(-603)를 응답받으면", 400) { exchange ->
                respond(exchange = exchange, statusCode = 400, body = """{"code":-603}""")
            },
            Triple("500 오류를 응답받으면", 500) { exchange ->
                respond(exchange = exchange, statusCode = 500, body = "{}")
            },
            Triple("503 오류를 응답받으면", 503) { exchange ->
                respond(exchange = exchange, statusCode = 503, body = "unavailable")
            }
        ).forEach { (condition, expectedStatusCode, handler) ->
            context(name = condition) {
                it(name = "사용자 정보 조회만 재시도 대상으로 분류한다.") {
                    server.createContext("/", handler)

                    val tokenFailure = shouldThrow<KakaoOAuthException> { client.findAccessTokenByCode(code = "login-code") }
                    val userFailure = shouldThrow<KakaoOAuthException> { client.findUserByAccessToken(accessToken = "access-token") }

                    assertSoftly {
                        tokenFailure.statusCode shouldBe expectedStatusCode
                        userFailure.statusCode shouldBe expectedStatusCode
                        tokenFailure.shouldNotBeInstanceOf<ConnectionFailed>()
                        userFailure.shouldBeInstanceOf<Temporary>()
                    }
                }
            }
        }

        listOf(
            Triple("유효하지 않은 인가 코드 오류를 응답받으면", 400, """{"error_code":"KOE320"}"""),
            Triple("돌아갈 주소 불일치 오류를 응답받으면", 400, """{"error_code":"KOE303"}"""),
            Triple("토큰 요청 횟수 초과 오류를 응답받으면", 400, """{"error_code":"KOE237"}"""),
            Triple("요청 값 오류(-2)를 응답받으면", 400, """{"code":-2}"""),
            Triple("권한 오류(-5)를 응답받으면", 403, """{"code":-5}"""),
            Triple("카카오 서비스 점검 또는 내부 문제 오류(-7)를 응답받으면", 400, """{"code":-7}"""),
            Triple("요청 횟수 초과 오류(-10)를 응답받으면", 400, """{"code":-10}"""),
            Triple("토큰 인증 오류(-401)를 응답받으면", 401, """{"code":-401}"""),
            Triple("카카오 서비스 점검 오류(-9798)를 응답받으면", 503, """{"code":-9798}"""),
            Triple("응답 형식이 올바르지 않으면", 200, "invalid"),
            Triple("필요한 값이 응답에 없으면", 200, "{}"),
            Triple("응답이 허용 크기를 초과하면", 200, "a".repeat(2_048))
        ).forEach { (condition, statusCode, body) ->
            val expectedStatusCode = statusCode.takeIf { it != 200 }
            context(name = condition) {
                it(name = "토큰 발급과 사용자 정보 조회 모두 재시도 대상에서 제외한다.") {
                    server.createContext("/") { exchange ->
                        respond(exchange = exchange, statusCode = statusCode, body = body)
                    }

                    val tokenFailure = shouldThrow<KakaoOAuthException> { client.findAccessTokenByCode(code = "login-code") }
                    val userFailure = shouldThrow<KakaoOAuthException> { client.findUserByAccessToken(accessToken = "access-token") }

                    assertSoftly {
                        tokenFailure.statusCode shouldBe expectedStatusCode
                        userFailure.statusCode shouldBe expectedStatusCode
                        tokenFailure.shouldNotBeInstanceOf<ConnectionFailed>()
                        userFailure.shouldBeInstanceOf<RequestFailed>()
                    }
                }
            }
        }
    }
})
