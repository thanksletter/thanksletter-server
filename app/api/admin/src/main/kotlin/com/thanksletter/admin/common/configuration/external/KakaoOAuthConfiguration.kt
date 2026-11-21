package com.thanksletter.admin.common.configuration.external

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class KakaoOAuthConfiguration {

    @Bean
    fun kakaoOAuthClient(
        kakaoOAuthProperties: KakaoOAuthProperties,
        objectMapper: ObjectMapper
    ): KakaoOAuthClient {
        return KakaoOAuthClient(
            clientId = kakaoOAuthProperties.clientId,
            clientSecret = kakaoOAuthProperties.clientSecret,
            redirectUri = kakaoOAuthProperties.redirectUri,
            connectTimeout = kakaoOAuthProperties.connectTimeout,
            readTimeout = kakaoOAuthProperties.readTimeout,
            maxResponseBytes = kakaoOAuthProperties.maxResponseSize.toBytes().toInt(),
            objectMapper = objectMapper
        )
    }
}
