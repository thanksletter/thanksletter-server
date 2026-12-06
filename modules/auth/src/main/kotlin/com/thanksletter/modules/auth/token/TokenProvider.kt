package com.thanksletter.modules.auth.token

import com.thanksletter.modules.auth.JwtProperties
import com.thanksletter.modules.auth.cipher.TokenClaimCipher
import com.thanksletter.modules.auth.exception.TokenTypeException
import com.thanksletter.modules.auth.token.TokenType.ACCESS
import com.thanksletter.modules.auth.token.TokenType.REFRESH
import io.jsonwebtoken.Claims
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import java.time.Duration
import java.util.Base64
import java.util.Date
import javax.crypto.SecretKey

class TokenProvider(
    private val jwtProperties: JwtProperties,
    private val tokenClaimCipher: TokenClaimCipher
) {

    companion object {
        private const val SEQ = "seq"
        private const val TOKEN_TYPE = "token_type"
        private const val SESSION_ID = "sid"
        private const val JWT_TYPE = "JWT"
        private const val MIN_SECRET_KEY_BYTES = 32
    }

    private val signingKey: SecretKey = createSigningKey(secretKey = jwtProperties.secretKey)

    fun createToken(accessTokenClaims: AccessTokenClaims): ThanksLetterToken {
        val now = Date()
        val accessToken = generateToken(
            accessTokenClaims = accessTokenClaims,
            tokenType = ACCESS,
            expiry = getExpiry(
                now = now,
                expiredTime = jwtProperties.accessExpiredTime
            )
        )
        val refreshToken = generateToken(
            accessTokenClaims = accessTokenClaims,
            tokenType = REFRESH,
            expiry = getExpiry(
                now = now,
                expiredTime = jwtProperties.refreshExpiredTime
            )
        )
        return ThanksLetterToken(
            accessToken = accessToken,
            refreshToken = refreshToken,
            accessTokenExpiresInSeconds = jwtProperties.accessExpiredTime,
            refreshTokenExpiresInSeconds = jwtProperties.refreshExpiredTime
        )
    }

    fun findAccessTokenClaims(accessToken: String): AccessTokenClaims? {
        return findTokenClaims(
            token = accessToken,
            tokenType = ACCESS
        )
    }

    fun findRefreshTokenClaims(refreshToken: String): AccessTokenClaims? {
        return findTokenClaims(
            token = refreshToken,
            tokenType = REFRESH
        )
    }

    private fun findTokenClaims(
        token: String,
        tokenType: TokenType
    ): AccessTokenClaims? {
        val claims = parseClaims(token = token) ?: return null
        if (claims[TOKEN_TYPE] != tokenType.name) {
            return null
        }
        val encryptedUserSeq = claims[SEQ] as? String ?: return null
        val sessionId = claims[SESSION_ID] as? String ?: return null
        val userSeq = tokenClaimCipher.decrypt(cipherText = encryptedUserSeq)?.toLongOrNull() ?: return null
        return AccessTokenClaims(
            userSeq = userSeq,
            sessionId = sessionId
        )
    }

    private fun createSigningKey(secretKey: String): SecretKey {
        val secretKeyBytes = runCatching { Base64.getDecoder().decode(secretKey) }.getOrNull()
        check(secretKeyBytes != null && MIN_SECRET_KEY_BYTES <= secretKeyBytes.size) {
            "로그인 토큰 설정값이 올바르지 않습니다."
        }
        return Keys.hmacShaKeyFor(secretKeyBytes)
    }

    private fun generateToken(
        accessTokenClaims: AccessTokenClaims,
        tokenType: TokenType,
        expiry: Date
    ): String {
        try {
            return Jwts.builder()
                .header().type(JWT_TYPE).and()
                .expiration(expiry)
                .claim(
                    SEQ,
                    tokenClaimCipher.encrypt(plainText = accessTokenClaims.userSeq.toString())
                )
                .claim(
                    TOKEN_TYPE,
                    tokenType.name
                )
                .claim(
                    SESSION_ID,
                    accessTokenClaims.sessionId
                )
                .signWith(
                    signingKey,
                    Jwts.SIG.HS256
                )
                .compact()
        } catch (ex: JwtException) {
            throw TokenTypeException(
                message = "로그인 토큰을 발급하지 못했습니다.",
                cause = ex
            )
        }
    }

    private fun parseClaims(token: String): Claims? {
        try {
            return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .payload
        } catch (ex: JwtException) {
            return null
        } catch (ex: IllegalArgumentException) {
            return null
        }
    }

    private fun getExpiry(
        now: Date,
        expiredTime: Int
    ): Date {
        return Date(now.time + Duration.ofSeconds(expiredTime.toLong()).toMillis())
    }
}
