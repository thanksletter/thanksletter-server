package com.thanksletter.admin.common.configuration.external

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.util.unit.DataSize

@ConfigurationProperties(prefix = "oauth.kakao")
data class KakaoOAuthProperties(
    val clientId: String,
    val clientSecret: String,
    val redirectUri: String,
    val connectTimeout: Duration,
    val readTimeout: Duration,
    val maxResponseSize: DataSize
)
