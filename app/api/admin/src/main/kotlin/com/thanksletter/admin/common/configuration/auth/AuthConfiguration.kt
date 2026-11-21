package com.thanksletter.admin.common.configuration.auth

import com.thanksletter.modules.auth.JwtProperties
import com.thanksletter.modules.auth.cipher.TokenClaimCipher
import com.thanksletter.modules.auth.token.TokenProvider
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AuthConfiguration {

    @Bean
    fun jwtProperties(
        @Value(value = "\${jwt.secret-key}") secretKey: String,
        @Value(value = "\${jwt.payload-secret-key}") payloadSecretKey: String,
        @Value(value = "\${jwt.salt}") salt: String,
        @Value(value = "\${jwt.access-expired-time}") accessExpiredTime: Int,
        @Value(value = "\${jwt.refresh-expired-time}") refreshExpiredTime: Int
    ): JwtProperties {
        return JwtProperties(
            secretKey = secretKey,
            payloadSecretKey = payloadSecretKey,
            salt = salt,
            accessExpiredTime = accessExpiredTime,
            refreshExpiredTime = refreshExpiredTime
        )
    }

    @Bean
    fun tokenClaimCipher(jwtProperties: JwtProperties): TokenClaimCipher {
        return TokenClaimCipher(jwtProperties = jwtProperties)
    }

    @Bean
    fun tokenProvider(
        jwtProperties: JwtProperties,
        tokenClaimCipher: TokenClaimCipher
    ): TokenProvider {
        return TokenProvider(
            jwtProperties = jwtProperties,
            tokenClaimCipher = tokenClaimCipher
        )
    }
}
