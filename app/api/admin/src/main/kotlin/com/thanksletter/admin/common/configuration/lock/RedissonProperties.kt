package com.thanksletter.admin.common.configuration.lock

import java.time.Duration
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "redisson")
data class RedissonProperties(
    val address: String,
    val password: String?,
    val connectTimeout: Duration,
    val timeout: Duration
) {

    override fun toString(): String {
        return "RedissonProperties(connectTimeout=$connectTimeout, timeout=$timeout)"
    }
}
