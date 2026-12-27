package com.thanksletter.app.common.configuration.external

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.util.unit.DataSize

@ConfigurationProperties(prefix = "oauth.google")
data class GoogleOAuthProperties(
    val clientId: String,
    val clientSecret: String,
    val redirectUri: String,
    val connectTimeout: Duration,
    val readTimeout: Duration,
    val maxResponseSize: DataSize
)
