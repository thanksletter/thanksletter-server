package com.thanksletter.app.core.shorturl.configuration

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "short-url")
data class ShortUrlProperties(
    val baseUrl: String,
    val redirectBaseUrl: String
)
