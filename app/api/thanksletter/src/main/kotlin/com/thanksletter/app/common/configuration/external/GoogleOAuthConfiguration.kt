package com.thanksletter.app.common.configuration.external

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.external.oauth.google.GoogleOAuthClient
import com.thanksletter.modules.oauth.google.GoogleOAuthRetryClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class GoogleOAuthConfiguration {

    @Bean
    fun googleOAuthClient(
        googleOAuthProperties: GoogleOAuthProperties,
        objectMapper: ObjectMapper
    ): GoogleOAuthClient {
        return GoogleOAuthClient(
            clientId = googleOAuthProperties.clientId,
            clientSecret = googleOAuthProperties.clientSecret,
            redirectUri = googleOAuthProperties.redirectUri,
            connectTimeout = googleOAuthProperties.connectTimeout,
            readTimeout = googleOAuthProperties.readTimeout,
            maxResponseBytes = googleOAuthProperties.maxResponseSize.toBytes().toInt(),
            objectMapper = objectMapper
        )
    }

    @Bean
    fun googleOAuthRetryClient(googleOAuthClient: GoogleOAuthClient): GoogleOAuthRetryClient {
        return GoogleOAuthRetryClient(googleOAuthClient = googleOAuthClient)
    }
}
