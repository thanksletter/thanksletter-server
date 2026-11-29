package com.thanksletter.modules.security

import com.ulisesbocchio.jasyptspringbootstarter.JasyptSpringBootAutoConfiguration
import java.util.UUID
import org.jasypt.encryption.StringEncryptor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.security.crypto.keygen.KeyGenerators

@DisplayName(value = "[IntegrationTest] 설정값 복호화 통합 테스트")
internal class JasyptDecryptionIntegrationTest {

    companion object {
        private const val ENCRYPTOR_BEAN_NAME = "jasyptStringEncryptor"
        private const val SETTING_NAME = "thanksletter.secret"
        private const val SETTING_VALUE = "thanksletter-secret-value"
    }

    @Test
    @DisplayName(value = "ENC로 감싼 설정값을 조회하면 복호화한 값을 응답한다.")
    fun encryptedSettingDecryptionTest() {
        val stringEncryptor = AesStringEncryptor(
            password = UUID.randomUUID().toString(),
            salt = KeyGenerators.string().generateKey()
        )
        val encryptedValue = stringEncryptor.encrypt(message = SETTING_VALUE)

        ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JasyptSpringBootAutoConfiguration::class.java))
            .withBean(
                ENCRYPTOR_BEAN_NAME,
                StringEncryptor::class.java,
                { stringEncryptor }
            )
            .withPropertyValues("$SETTING_NAME=ENC($encryptedValue)")
            .run { assertEquals(SETTING_VALUE, it.environment.getProperty(SETTING_NAME)) }
    }
}
