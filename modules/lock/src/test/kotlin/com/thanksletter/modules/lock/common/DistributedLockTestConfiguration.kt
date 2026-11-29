package com.thanksletter.modules.lock.common

import com.thanksletter.modules.lock.DistributedLockAspect
import org.redisson.Redisson
import org.redisson.api.RedissonClient
import org.redisson.config.Config
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.EnableAspectJAutoProxy
import org.springframework.context.annotation.Import
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.EnableTransactionManagement

@Configuration
@EnableAspectJAutoProxy
@EnableTransactionManagement
@Import(
    value = [
        DistributedLockAspect::class,
        DistributedLockTestService::class
    ]
)
class DistributedLockTestConfiguration {

    @Bean(destroyMethod = "shutdown")
    fun redissonClient(@Value(value = "\${redisson.address}") address: String): RedissonClient {
        val config = Config()
        config.useSingleServer()
            .setAddress(address)
        val redissonClient = Redisson.create(config)
        return redissonClient
    }

    @Bean
    fun transactionManager(): PlatformTransactionManager {
        val transactionManager = FakeTransactionManager()
        return transactionManager
    }
}
