package com.thanksletter.admin.common.configuration.security

import com.thanksletter.modules.security.AesStringEncryptor
import org.jasypt.encryption.StringEncryptor
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.env.Environment

@Configuration
class JasyptConfiguration {

    companion object {
        private const val PASSWORD_PROPERTY = "encryption.password"
        private const val SALT_PROPERTY = "encryption.salt"
    }

    @Bean(name = ["jasyptStringEncryptor"])
    fun jasyptStringEncryptor(environment: Environment): StringEncryptor {
        val stringEncryptor = AesStringEncryptor(
            password = environment.getProperty(PASSWORD_PROPERTY).orEmpty(),
            salt = environment.getProperty(SALT_PROPERTY).orEmpty()
        )
        return stringEncryptor
    }
}
