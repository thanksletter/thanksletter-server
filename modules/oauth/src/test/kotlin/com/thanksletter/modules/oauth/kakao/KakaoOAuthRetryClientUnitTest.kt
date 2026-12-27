package com.thanksletter.modules.oauth.kakao

import ch.qos.logback.classic.Level.WARN
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.dto.query.KakaoUserDto
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.oauth.configuration.RetryConfiguration
import com.thanksletter.modules.oauth.log
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.net.ConnectException
import java.net.http.HttpTimeoutException
import java.util.function.Supplier
import org.springframework.context.annotation.AnnotationConfigApplicationContext
import org.springframework.retry.backoff.Sleeper
import org.springframework.web.client.ResourceAccessException

class KakaoOAuthRetryClientUnitTest : DescribeSpec(body = {
    val code = "login-code"
    val accessToken = "access-token"
    val kakaoUser = KakaoUserDto(
        id = "1001",
        nickname = null,
        profileImageUrl = null,
        email = null,
        gender = null,
        ageRange = null,
        birthday = null,
        birthdayType = null
    )
    val connectionFailure = KakaoOAuthException.of(
        message = "connection failure",
        statusCode = null,
        errorCode = null,
        cause = ResourceAccessException("connection failure", ConnectException())
    )
    val responseTimeout = KakaoOAuthException.of(
        message = "response timeout",
        statusCode = null,
        errorCode = null,
        cause = ResourceAccessException("response timeout", HttpTimeoutException("response timeout"))
    )
    val serverError = KakaoOAuthException.of(
        message = "server error",
        statusCode = 503,
        errorCode = null,
        cause = null
    )
    val invalidCode = KakaoOAuthException.of(
        message = "invalid code",
        statusCode = 400,
        errorCode = "KOE320",
        cause = null
    )
    val unauthorized = KakaoOAuthException.of(
        message = "unauthorized",
        statusCode = 401,
        errorCode = null,
        cause = null
    )
    val retryDelays = mutableListOf<Long>()
    val logAppender = ListAppender<ILoggingEvent>()
    val logger = log as Logger
    lateinit var kakaoOAuthClient: KakaoOAuthClient
    lateinit var applicationContext: AnnotationConfigApplicationContext
    lateinit var kakaoOAuthRetryClient: KakaoOAuthRetryClient

    beforeEach {
        kakaoOAuthClient = mockk<KakaoOAuthClient>()
        retryDelays.clear()
        logAppender.list.clear()
        logAppender.start()
        logger.addAppender(logAppender)
        applicationContext = AnnotationConfigApplicationContext()
        applicationContext.registerBean(KakaoOAuthClient::class.java, Supplier { kakaoOAuthClient })
        applicationContext.registerBean(Sleeper::class.java, Supplier { Sleeper { delay -> retryDelays.add(delay) } })
        applicationContext.register(RetryConfiguration::class.java, KakaoOAuthRetryClient::class.java)
        applicationContext.refresh()
        kakaoOAuthRetryClient = applicationContext.getBean(KakaoOAuthRetryClient::class.java)
    }

    afterEach {
        logger.detachAppender(logAppender)
        applicationContext.close()
    }

    describe(name = "카카오 토큰 발급") {
        context(name = "첫 요청에서 카카오와 연결하지 못하면") {
            it(name = "한 번 재시도해 토큰을 발급받는다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws connectionFailure andThen accessToken

                val issuedAccessToken = kakaoOAuthRetryClient.findAccessTokenByCode(code = code)

                issuedAccessToken shouldBe accessToken
                verify(exactly = 2) { kakaoOAuthClient.findAccessTokenByCode(code = code) }
            }
        }

        context(name = "재시도에서 인가 코드가 유효하지 않으면") {
            it(name = "마지막 요청의 KakaoOAuthException 예외가 발생한다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws connectionFailure andThenThrows invalidCode

                val exception = shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findAccessTokenByCode(code = code) }

                exception shouldBe invalidCode
            }
        }

        context(name = "카카오와 계속 연결하지 못하면") {
            it(name = "두 번만 요청하고 KakaoOAuthException 예외가 발생한다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws connectionFailure

                val exception = shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findAccessTokenByCode(code = code) }

                exception shouldBe connectionFailure
                verify(exactly = 2) { kakaoOAuthClient.findAccessTokenByCode(code = code) }
            }
        }

        context(name = "응답 시간을 초과하면") {
            it(name = "인가 코드를 다시 사용하지 않는다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws responseTimeout

                shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findAccessTokenByCode(code = code) }

                verify(exactly = 1) { kakaoOAuthClient.findAccessTokenByCode(code = code) }
            }
        }

        context(name = "인가 코드가 유효하지 않으면") {
            it(name = "재시도하지 않고 KakaoOAuthException 예외가 발생한다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws invalidCode

                val exception = shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findAccessTokenByCode(code = code) }

                exception shouldBe invalidCode
                verify(exactly = 1) { kakaoOAuthClient.findAccessTokenByCode(code = code) }
            }
        }
    }

    describe(name = "카카오 사용자 정보 조회") {
        listOf(
            "연결하지 못하면" to connectionFailure,
            "응답 시간을 초과하면" to responseTimeout,
            "서버 오류를 응답받으면" to serverError
        ).forEach { (condition, failure) ->
            context(name = "첫 요청에서 $condition") {
                it(name = "한 번 재시도해 사용자 정보를 조회한다.") {
                    every { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) } throws failure andThen kakaoUser

                    val foundUser = kakaoOAuthRetryClient.findUserByAccessToken(accessToken = accessToken)

                    foundUser shouldBe kakaoUser
                    verify(exactly = 2) { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) }
                }
            }
        }

        context(name = "서버 오류를 계속 응답받으면") {
            it(name = "두 번만 요청하고 KakaoOAuthException 예외가 발생한다.") {
                every { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) } throws serverError

                val exception = shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findUserByAccessToken(accessToken = accessToken) }

                exception shouldBe serverError
                verify(exactly = 2) { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) }
            }
        }

        context(name = "인증 오류를 응답받으면") {
            it(name = "재시도하지 않는다.") {
                every { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) } throws unauthorized

                shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findUserByAccessToken(accessToken = accessToken) }

                verify(exactly = 1) { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) }
            }
        }
    }

    describe(name = "카카오 재시도 대기 시간") {
        context(name = "여러 요청이 재시도하면") {
            it(name = "100ms 이상 300ms 이하에서 무작위로 대기한다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws connectionFailure
                every { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) } throws serverError

                repeat(times = 20) {
                    shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findAccessTokenByCode(code = code) }
                    shouldThrow<KakaoOAuthException> { kakaoOAuthRetryClient.findUserByAccessToken(accessToken = accessToken) }
                }

                assertSoftly {
                    retryDelays.size shouldBe 40
                    retryDelays.all { it in 100L..300L } shouldBe true
                    retryDelays.distinct().size shouldNotBe 1
                }
            }
        }
    }

    describe(name = "카카오 요청 실패 로그") {
        context(name = "첫 요청에서 카카오 내부 오류를 응답받고 재시도에 성공하면") {
            it(name = "상태 코드와 카카오 오류 코드를 경고 로그로 한 번 기록한다.") {
                val internalError = KakaoOAuthException.of(
                    message = "카카오 오류 코드: -1",
                    statusCode = 400,
                    errorCode = "-1",
                    cause = null
                )
                every { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) } throws internalError andThen kakaoUser

                kakaoOAuthRetryClient.findUserByAccessToken(accessToken = accessToken)

                val event = logAppender.list.single()
                assertSoftly {
                    event.level shouldBe WARN
                    event.argumentArray.toList() shouldBe listOf(internalError.statusCode, internalError.message)
                }
            }
        }
    }
})
