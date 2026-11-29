package com.thanksletter.modules.security

import org.jasypt.encryption.StringEncryptor
import org.springframework.security.crypto.encrypt.Encryptors
import org.springframework.security.crypto.encrypt.TextEncryptor

class AesStringEncryptor(
    password: String,
    salt: String
) : StringEncryptor {

    companion object {
        private val SALT_PATTERN = Regex(pattern = "^([0-9a-fA-F]{2}){8,}$")
    }

    private val textEncryptor: TextEncryptor = createTextEncryptor(
        password = password,
        salt = salt
    )

    override fun encrypt(message: String): String {
        val encryptedMessage = textEncryptor.encrypt(message)
        return encryptedMessage
    }

    override fun decrypt(encryptedMessage: String): String {
        val message = textEncryptor.decrypt(encryptedMessage)
        return message
    }

    private fun createTextEncryptor(
        password: String,
        salt: String
    ): TextEncryptor {
        val validKey = password.isNotBlank()
                && SALT_PATTERN.matches(input = salt)
        check(value = validKey) { "설정값 암호화 키가 올바르지 않습니다." }
        val textEncryptor = Encryptors.delux(
            password,
            salt
        )
        return textEncryptor
    }
}
