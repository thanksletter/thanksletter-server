package com.thanksletter.app.common.configuration.external

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "file-storage.s3")
data class S3Properties(
    val bucket: String,
    val region: String,
    val endpoint: String?,
    val pathStyleAccess: Boolean,
    val accessKey: String?,
    val secretKey: String?,
    val apiCallTimeout: Duration,
    val apiCallAttemptTimeout: Duration
)
