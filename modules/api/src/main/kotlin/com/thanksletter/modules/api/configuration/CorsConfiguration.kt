package com.thanksletter.modules.api.configuration

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class CorsConfiguration(
    @Value(value = "\${cors.allowed-origins}") private val allowedOrigins: Array<String>
) : WebMvcConfigurer {

    companion object {
        private const val API_PATH_PATTERN = "/api/**"
        private val ALLOWED_METHODS = arrayOf(
            "GET",
            "POST",
            "PUT",
            "PATCH",
            "DELETE"
        )
    }

    override fun addCorsMappings(registry: CorsRegistry) {
        registry.addMapping(API_PATH_PATTERN)
            .allowedOrigins(*allowedOrigins)
            .allowedMethods(*ALLOWED_METHODS)
            .allowCredentials(true)
    }
}
