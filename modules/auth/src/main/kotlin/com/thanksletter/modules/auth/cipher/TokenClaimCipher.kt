package com.thanksletter.modules.auth.cipher

import com.thanksletter.modules.auth.JwtProperties
import com.thanksletter.modules.auth.exception.TokenTypeException
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class TokenClaimCipher(
    jwtProperties: JwtProperties
) {

    companion object {
        private const val KEY_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"
        private const val SECRET_KEY_ALGORITHM = "AES"
        private const val KEY_ITERATIONS = 600_000
        private const val KEY_LENGTH = 256
        private const val IV_SIZE = 12
        private const val TAG_LENGTH = 128
        private val secureRandom = SecureRandom()
    }

    private val secretKeySpec: SecretKeySpec = createSecretKeySpec(
        payloadSecretKey = jwtProperties.payloadSecretKey,
        salt = jwtProperties.salt
    )

    fun encrypt(plainText: String): String {
        val iv = ByteArray(IV_SIZE)
        secureRandom.nextBytes(iv)
        val encrypted = try {
            applyCipher(
                operationMode = Cipher.ENCRYPT_MODE,
                iv = iv,
                cipherTarget = plainText.toByteArray(StandardCharsets.UTF_8)
            )
        } catch (ex: GeneralSecurityException) {
            throw TokenTypeException(
                message = "로그인 토큰을 발급하지 못했습니다.",
                cause = ex
            )
        }
        return Base64.getEncoder().encodeToString(iv + encrypted)
    }

    fun decrypt(cipherText: String): String? {
        val decoded = runCatching { Base64.getDecoder().decode(cipherText) }.getOrNull() ?: return null
        if (decoded.size <= IV_SIZE) {
            return null
        }
        try {
            val decrypted = applyCipher(
                operationMode = Cipher.DECRYPT_MODE,
                iv = decoded.copyOfRange(0, IV_SIZE),
                cipherTarget = decoded.copyOfRange(IV_SIZE, decoded.size)
            )
            return String(decrypted, StandardCharsets.UTF_8)
        } catch (ex: GeneralSecurityException) {
            return null
        }
    }

    private fun createSecretKeySpec(
        payloadSecretKey: String,
        salt: String
    ): SecretKeySpec {
        try {
            val keySpec = PBEKeySpec(
                payloadSecretKey.toCharArray(),
                salt.toByteArray(),
                KEY_ITERATIONS,
                KEY_LENGTH
            )
            val secretKey = SecretKeyFactory.getInstance(KEY_ALGORITHM).generateSecret(keySpec)
            return SecretKeySpec(
                secretKey.encoded,
                SECRET_KEY_ALGORITHM
            )
        } catch (ex: GeneralSecurityException) {
            throw IllegalStateException(
                "로그인 토큰 설정값을 적용하지 못했습니다.",
                ex
            )
        }
    }

    private fun applyCipher(
        operationMode: Int,
        iv: ByteArray,
        cipherTarget: ByteArray
    ): ByteArray {
        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        val parameterSpec = GCMParameterSpec(
            TAG_LENGTH,
            iv
        )
        cipher.init(
            operationMode,
            secretKeySpec,
            parameterSpec
        )
        return cipher.doFinal(cipherTarget)
    }
}
