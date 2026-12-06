package com.thanksletter.modules.auth.token

import com.thanksletter.modules.auth.JwtProperties
import com.thanksletter.modules.auth.cipher.TokenClaimCipher
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Base64

class TokenProviderUnitTest : DescribeSpec({
    val secureRandom = SecureRandom()

    fun createRandomSecret(): String {
        val secret = ByteArray(32)
        secureRandom.nextBytes(secret)
        return Base64.getEncoder().encodeToString(secret)
    }

    fun createJwtProperties(secretKey: String): JwtProperties {
        return JwtProperties(
            secretKey = secretKey,
            payloadSecretKey = createRandomSecret(),
            salt = createRandomSecret(),
            accessExpiredTime = 600,
            refreshExpiredTime = 3_600
        )
    }

    fun createTokenProvider(jwtProperties: JwtProperties): TokenProvider {
        return TokenProvider(
            jwtProperties = jwtProperties,
            tokenClaimCipher = TokenClaimCipher(jwtProperties = jwtProperties)
        )
    }

    fun readPayload(token: String): String {
        return String(
            Base64.getUrlDecoder().decode(token.split(".")[1]),
            StandardCharsets.UTF_8
        )
    }

    val accessTokenClaims = AccessTokenClaims(
        userSeq = 12_345L,
        sessionId = "session-1"
    )

    describe("토큰 발급") {
        context("사용자 정보가 주어지면") {
            it("액세스 토큰과 리프레시 토큰 내용에 사용자 식별자 원문이 보이지 않는다.") {
                val tokenProvider = createTokenProvider(jwtProperties = createJwtProperties(secretKey = createRandomSecret()))

                val token = tokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                assertSoftly {
                    readPayload(token = token.accessToken) shouldNotContain "12345"
                    readPayload(token = token.refreshToken) shouldNotContain "12345"
                }
            }

            it("설정한 만료 시간을 함께 응답한다.") {
                val tokenProvider = createTokenProvider(jwtProperties = createJwtProperties(secretKey = createRandomSecret()))

                val token = tokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                assertSoftly {
                    token.accessTokenExpiresInSeconds shouldBe 600
                    token.refreshTokenExpiresInSeconds shouldBe 3_600
                }
            }
        }
    }

    describe("액세스 토큰 확인") {
        context("발급한 액세스 토큰이면") {
            it("사용자 식별자와 세션 ID를 응답한다.") {
                val tokenProvider = createTokenProvider(jwtProperties = createJwtProperties(secretKey = createRandomSecret()))
                val token = tokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                val result = tokenProvider.findAccessTokenClaims(accessToken = token.accessToken)

                result shouldBe accessTokenClaims
            }
        }

        context("액세스 토큰 대신 리프레시 토큰을 확인하면") {
            it("null을 응답한다.") {
                val tokenProvider = createTokenProvider(jwtProperties = createJwtProperties(secretKey = createRandomSecret()))
                val token = tokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                val result = tokenProvider.findAccessTokenClaims(accessToken = token.refreshToken)

                result.shouldBeNull()
            }
        }

        context("서명 키만 다른 발급기로 발급한 토큰이면") {
            it("null을 응답한다.") {
                val jwtProperties = createJwtProperties(secretKey = createRandomSecret())
                val otherTokenProvider = createTokenProvider(jwtProperties = jwtProperties.copy(secretKey = createRandomSecret()))
                val tokenProvider = createTokenProvider(jwtProperties = jwtProperties)
                val token = otherTokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                val result = tokenProvider.findAccessTokenClaims(accessToken = token.accessToken)

                result.shouldBeNull()
            }
        }

        context("만료된 액세스 토큰이면") {
            it("null을 응답한다.") {
                val jwtProperties = createJwtProperties(secretKey = createRandomSecret()).copy(accessExpiredTime = -60)
                val tokenProvider = createTokenProvider(jwtProperties = jwtProperties)
                val token = tokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                val result = tokenProvider.findAccessTokenClaims(accessToken = token.accessToken)

                result.shouldBeNull()
            }
        }

        context("JWT 형식이 아닌 문자열이면") {
            it("null을 응답한다.") {
                val tokenProvider = createTokenProvider(jwtProperties = createJwtProperties(secretKey = createRandomSecret()))

                val result = tokenProvider.findAccessTokenClaims(accessToken = "not-a-token")

                result.shouldBeNull()
            }
        }
    }

    describe("리프레시 토큰 확인") {
        context("발급한 리프레시 토큰이면") {
            it("사용자 식별자와 세션 ID를 응답한다.") {
                val tokenProvider = createTokenProvider(jwtProperties = createJwtProperties(secretKey = createRandomSecret()))
                val token = tokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                val result = tokenProvider.findRefreshTokenClaims(refreshToken = token.refreshToken)

                result shouldBe accessTokenClaims
            }
        }

        context("액세스 토큰이면") {
            it("null을 응답한다.") {
                val tokenProvider = createTokenProvider(jwtProperties = createJwtProperties(secretKey = createRandomSecret()))
                val token = tokenProvider.createToken(accessTokenClaims = accessTokenClaims)

                val result = tokenProvider.findRefreshTokenClaims(refreshToken = token.accessToken)

                result.shouldBeNull()
            }
        }
    }

    describe("토큰 발급기 생성") {
        context("서명 키가 32바이트보다 짧으면") {
            it("IllegalStateException이 발생한다.") {
                val shortSecretKey = Base64.getEncoder().encodeToString(ByteArray(16))

                shouldThrow<IllegalStateException> {
                    createTokenProvider(jwtProperties = createJwtProperties(secretKey = shortSecretKey))
                }
            }
        }
    }
})
