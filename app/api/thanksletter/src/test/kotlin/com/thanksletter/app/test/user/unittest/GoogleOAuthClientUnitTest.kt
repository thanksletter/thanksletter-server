package com.thanksletter.app.test.user.unittest

import com.fasterxml.jackson.databind.ObjectMapper
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import com.thanksletter.external.oauth.google.GoogleOAuthClient
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException.ConnectionFailed
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException.RequestFailed
import com.thanksletter.external.oauth.google.exception.GoogleOAuthException.Temporary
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

class GoogleOAuthClientUnitTest : DescribeSpec(body = {
    val googleOAuthClient = GoogleOAuthClient(
        clientId = "client-id",
        clientSecret = "client-secret",
        redirectUri = "https://www.thanksletter.com/login/callback",
        connectTimeout = Duration.ofSeconds(1),
        readTimeout = Duration.ofSeconds(1),
        maxResponseBytes = 1_024,
        objectMapper = ObjectMapper()
    )

    describe(name = "구글 로그인 주소 생성") {
        context(name = "로그인 주소를 생성하면") {
            it(name = "이름과 프로필 사진 권한만 요청한다.") {
                val authorizationUrl = googleOAuthClient.createAuthorizationUrl(state = "state")

                val queryParams = UriComponentsBuilder.fromUriString(authorizationUrl).build().queryParams
                queryParams.getFirst("scope") shouldBe "openid%20profile"
            }
        }
    }

    describe(name = "구글 요청") {
        lateinit var server: HttpServer
        lateinit var client: GoogleOAuthClient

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
            client = GoogleOAuthClient(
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

        context(name = "구글이 사용자 정보를 응답하면") {
            it(name = "사용자 고유 번호, 이름, 프로필 사진 주소를 반환한다.") {
                server.createContext("/") { exchange ->
                    respond(
                        exchange = exchange,
                        statusCode = 200,
                        body = """{"sub":"1001","name":"홍길동","picture":"https://image.example.com/1001.jpg"}"""
                    )
                }

                val user = client.findUserByAccessToken(accessToken = "access-token")

                assertSoftly {
                    user.id shouldBe "1001"
                    user.nickname shouldBe "홍길동"
                    user.profileImageUrl shouldBe "https://image.example.com/1001.jpg"
                }
            }
        }

        context(name = "인가 코드가 만료됐거나 이미 사용한 코드이면") {
            it(name = "인가 코드 오류로 구분한다.") {
                server.createContext("/") { exchange ->
                    respond(
                        exchange = exchange,
                        statusCode = 400,
                        body = """{"error":"invalid_grant"}"""
                    )
                }

                val failure = shouldThrow<GoogleOAuthException> { client.findAccessTokenByCode(code = "login-code") }

                failure.isInvalidAuthorizationCode() shouldBe true
            }
        }

        context(name = "구글이 연결을 거부하면") {
            it(name = "토큰 발급과 사용자 정보 조회 모두 재시도 대상으로 분류한다.") {
                server.stop(0)

                val tokenFailure = shouldThrow<GoogleOAuthException> { client.findAccessTokenByCode(code = "login-code") }
                val userFailure = shouldThrow<GoogleOAuthException> { client.findUserByAccessToken(accessToken = "access-token") }

                assertSoftly {
                    tokenFailure.shouldBeInstanceOf<ConnectionFailed>()
                    userFailure.shouldBeInstanceOf<Temporary>()
                }
            }
        }

        context(name = "구글과 연결하는 시간이 제한 시간을 초과하면") {
            it(name = "토큰 발급과 사용자 정보 조회 모두 재시도 대상으로 분류한다.") {
                val connectTimeout = HttpConnectTimeoutException("connect timeout")
                val failure = GoogleOAuthException.of(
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

                    val tokenFailure = shouldThrow<GoogleOAuthException> { client.findAccessTokenByCode(code = "login-code") }
                    val userFailure = shouldThrow<GoogleOAuthException> { client.findUserByAccessToken(accessToken = "access-token") }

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
            Triple("유효하지 않은 인가 코드 오류를 응답받으면", 400, """{"error":"invalid_grant"}"""),
            Triple("돌아갈 주소 불일치 오류를 응답받으면", 400, """{"error":"redirect_uri_mismatch"}"""),
            Triple("클라이언트 인증 오류를 응답받으면", 401, """{"error":"invalid_client"}"""),
            Triple("요청 횟수 초과 오류를 응답받으면", 429, """{"error":"rate_limit_exceeded"}"""),
            Triple("응답 형식이 올바르지 않으면", 200, "invalid"),
            Triple("필요한 값이 응답에 없으면", 200, "{}"),
            Triple("필요한 값이 null이면", 200, """{"access_token":null,"sub":null}"""),
            Triple("응답이 허용 크기를 초과하면", 200, "a".repeat(2_048))
        ).forEach { (condition, statusCode, body) ->
            val expectedStatusCode = statusCode.takeIf { it != 200 }
            context(name = condition) {
                it(name = "토큰 발급과 사용자 정보 조회 모두 재시도 대상에서 제외한다.") {
                    server.createContext("/") { exchange ->
                        respond(exchange = exchange, statusCode = statusCode, body = body)
                    }

                    val tokenFailure = shouldThrow<GoogleOAuthException> { client.findAccessTokenByCode(code = "login-code") }
                    val userFailure = shouldThrow<GoogleOAuthException> { client.findUserByAccessToken(accessToken = "access-token") }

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
