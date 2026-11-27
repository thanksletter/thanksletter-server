package com.thanksletter.storage.rdb.common.configuration

import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.Optional
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.autoconfigure.transaction.TransactionManagerCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.auditing.DateTimeProvider
import org.springframework.data.jpa.repository.config.EnableJpaAuditing
import org.springframework.data.jpa.repository.config.EnableJpaRepositories
import org.springframework.transaction.support.AbstractPlatformTransactionManager

@Configuration
@EnableJpaAuditing(dateTimeProviderRef = "utcDateTimeProvider")
@EnableJpaRepositories(basePackages = ["com.thanksletter.storage.rdb"])
@EntityScan(basePackages = ["com.thanksletter.storage.rdb"])
class JpaConfig {

    companion object {
        private const val TRANSACTION_TIMEOUT_SECONDS = 3
    }

    @Bean
    fun utcDateTimeProvider(): DateTimeProvider {
        return DateTimeProvider { Optional.of(LocalDateTime.now(UTC)) }
    }

    @Bean
    fun transactionTimeoutCustomizer(): TransactionManagerCustomizer<AbstractPlatformTransactionManager> {
        return TransactionManagerCustomizer { it.defaultTimeout = TRANSACTION_TIMEOUT_SECONDS }
    }
}
