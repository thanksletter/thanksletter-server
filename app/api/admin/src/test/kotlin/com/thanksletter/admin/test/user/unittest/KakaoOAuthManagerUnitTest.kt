package com.thanksletter.admin.test.user.unittest

import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.INVALID_SOCIAL_LOGIN_CODE
import com.thanksletter.admin.core.user.exception.UserCodeAndMessage.SOCIAL_LOGIN_UNAVAILABLE
import com.thanksletter.admin.core.user.exception.UserTypeException
import com.thanksletter.admin.core.user.facade.KakaoOAuthManager
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import com.thanksletter.external.oauth.kakao.dto.query.KakaoUserDto
import com.thanksletter.external.oauth.kakao.exception.KakaoOAuthException
import com.thanksletter.modules.api.configuration.RetryConfiguration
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

class KakaoOAuthManagerUnitTest : DescribeSpec(body = {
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
    val connectionFailure = KakaoOAuthException(
        message = "connection failure",
        statusCode = null,
        errorCode = null,
        cause = ResourceAccessException("connection failure", ConnectException())
    )
    val responseTimeout = KakaoOAuthException(
        message = "response timeout",
        statusCode = null,
        errorCode = null,
        cause = ResourceAccessException("response timeout", HttpTimeoutException("response timeout"))
    )
    val serverError = KakaoOAuthException(
        message = "server error",
        statusCode = 503,
        errorCode = null,
        cause = null
    )
    val invalidCode = KakaoOAuthException(
        message = "invalid code",
        statusCode = 400,
        errorCode = "KOE320",
        cause = null
    )
    val unauthorized = KakaoOAuthException(
        message = "unauthorized",
        statusCode = 401,
        errorCode = null,
        cause = null
    )
    lateinit var kakaoOAuthClient: KakaoOAuthClient
    lateinit var retryDelays: MutableList<Long>
    lateinit var applicationContext: AnnotationConfigApplicationContext
    lateinit var kakaoOAuthManager: KakaoOAuthManager

    beforeEach {
        kakaoOAuthClient = mockk<KakaoOAuthClient>()
        retryDelays = mutableListOf()
        applicationContext = AnnotationConfigApplicationContext()
        applicationContext.registerBean(KakaoOAuthClient::class.java, Supplier { kakaoOAuthClient })
        applicationContext.registerBean(Sleeper::class.java, Supplier { Sleeper { delay -> retryDelays.add(delay) } })
        applicationContext.register(RetryConfiguration::class.java, KakaoOAuthManager::class.java)
        applicationContext.refresh()
        kakaoOAuthManager = applicationContext.getBean(KakaoOAuthManager::class.java)
    }

    afterEach {
        applicationContext.close()
    }

    describe(name = "카카오 토큰 발급") {
        context(name = "첫 요청에서 카카오와 연결하지 못하면") {
            it(name = "한 번 재시도해 토큰을 발급받는다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws connectionFailure andThen accessToken

                val issuedAccessToken = kakaoOAuthManager.findAccessTokenByCode(code = code)

                issuedAccessToken shouldBe accessToken
                verify(exactly = 2) { kakaoOAuthClient.findAccessTokenByCode(code = code) }
            }
        }

        context(name = "재시도에서 인가 코드가 유효하지 않으면") {
            it(name = "INVALID_SOCIAL_LOGIN_CODE 예외가 발생한다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws connectionFailure andThenThrows invalidCode

                val exception = shouldThrow<UserTypeException> { kakaoOAuthManager.findAccessTokenByCode(code = code) }

                exception.codeAndMessage shouldBe INVALID_SOCIAL_LOGIN_CODE
            }
        }

        context(name = "카카오와 계속 연결하지 못하면") {
            it(name = "두 번만 요청하고 SOCIAL_LOGIN_UNAVAILABLE 예외가 발생한다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws connectionFailure

                val exception = shouldThrow<UserTypeException> { kakaoOAuthManager.findAccessTokenByCode(code = code) }

                exception.codeAndMessage shouldBe SOCIAL_LOGIN_UNAVAILABLE
                verify(exactly = 2) { kakaoOAuthClient.findAccessTokenByCode(code = code) }
            }
        }

        context(name = "응답 시간을 초과하면") {
            it(name = "인가 코드를 다시 사용하지 않는다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws responseTimeout

                shouldThrow<UserTypeException> { kakaoOAuthManager.findAccessTokenByCode(code = code) }

                verify(exactly = 1) { kakaoOAuthClient.findAccessTokenByCode(code = code) }
            }
        }

        context(name = "인가 코드가 유효하지 않으면") {
            it(name = "재시도하지 않고 INVALID_SOCIAL_LOGIN_CODE 예외가 발생한다.") {
                every { kakaoOAuthClient.findAccessTokenByCode(code = code) } throws invalidCode

                val exception = shouldThrow<UserTypeException> { kakaoOAuthManager.findAccessTokenByCode(code = code) }

                exception.codeAndMessage shouldBe INVALID_SOCIAL_LOGIN_CODE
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

                    val socialUser = kakaoOAuthManager.findSocialUserByAccessToken(accessToken = accessToken)

                    socialUser.socialAccount.subject shouldBe kakaoUser.id
                    verify(exactly = 2) { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) }
                }
            }
        }

        context(name = "서버 오류를 계속 응답받으면") {
            it(name = "두 번만 요청하고 SOCIAL_LOGIN_UNAVAILABLE 예외가 발생한다.") {
                every { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) } throws serverError

                val exception = shouldThrow<UserTypeException> { kakaoOAuthManager.findSocialUserByAccessToken(accessToken = accessToken) }

                exception.codeAndMessage shouldBe SOCIAL_LOGIN_UNAVAILABLE
                verify(exactly = 2) { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) }
            }
        }

        context(name = "인증 오류를 응답받으면") {
            it(name = "재시도하지 않는다.") {
                every { kakaoOAuthClient.findUserByAccessToken(accessToken = accessToken) } throws unauthorized

                shouldThrow<UserTypeException> { kakaoOAuthManager.findSocialUserByAccessToken(accessToken = accessToken) }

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
                    shouldThrow<UserTypeException> { kakaoOAuthManager.findAccessTokenByCode(code = code) }
                    shouldThrow<UserTypeException> { kakaoOAuthManager.findSocialUserByAccessToken(accessToken = accessToken) }
                }

                assertSoftly {
                    retryDelays.size shouldBe 40
                    retryDelays.all { it in 100L..300L } shouldBe true
                    retryDelays.distinct().size shouldNotBe 1
                }
            }
        }
    }
})
