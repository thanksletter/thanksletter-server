package com.thanksletter.admin

import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@ConfigurationPropertiesScan
@SpringBootApplication(scanBasePackages = ["com.thanksletter.admin", "com.thanksletter.modules.api", "com.thanksletter.modules.lock", "com.thanksletter.modules.oauth", "com.thanksletter.storage"])
class AdminApplication

val log: Logger = LoggerFactory.getLogger(AdminApplication::class.java)

fun main(args: Array<String>) {
    runApplication<AdminApplication>(*args)
}
