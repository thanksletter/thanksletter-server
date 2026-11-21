package com.thanksletter.admin

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@ConfigurationPropertiesScan
@EntityScan(basePackages = ["com.thanksletter.storage.rdb"])
@SpringBootApplication(scanBasePackages = ["com.thanksletter.admin", "com.thanksletter.modules.api", "com.thanksletter.modules.lock", "com.thanksletter.storage"])
@EnableJpaRepositories(basePackages = ["com.thanksletter.storage.rdb"])
class AdminApplication

val log: Logger = LoggerFactory.getLogger(AdminApplication::class.java)

fun main(args: Array<String>) {
    runApplication<AdminApplication>(*args)
}
