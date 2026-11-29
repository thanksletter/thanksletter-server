package com.thanksletter.admin.common.configuration.lock

import org.redisson.Redisson
import org.redisson.api.RedissonClient
import org.redisson.config.Config
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class RedissonConfiguration {

    @Bean(destroyMethod = "shutdown")
    fun redissonClient(redissonProperties: RedissonProperties): RedissonClient {
        val config = Config()
        config.useSingleServer()
            .setAddress(redissonProperties.address)
            .setPassword(redissonProperties.password)
            .setConnectTimeout(redissonProperties.connectTimeout.toMillis().toInt())
            .setTimeout(redissonProperties.timeout.toMillis().toInt())
        val redissonClient = Redisson.create(config)
        return redissonClient
    }
}
