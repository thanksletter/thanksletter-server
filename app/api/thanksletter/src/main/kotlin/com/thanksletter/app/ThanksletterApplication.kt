package com.thanksletter.app

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@ConfigurationPropertiesScan
@EntityScan(basePackages = ["com.thanksletter.storage.rdb"])
@SpringBootApplication(
    scanBasePackages = ["com.thanksletter"],
    exclude = [UserDetailsServiceAutoConfiguration::class]
)
@EnableJpaRepositories(basePackages = ["com.thanksletter.storage.rdb"])
class ThanksletterApplication

val log: Logger = LoggerFactory.getLogger(ThanksletterApplication::class.java)

fun main(args: Array<String>) {
    runApplication<ThanksletterApplication>(*args)
}
