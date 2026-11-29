package com.thanksletter.modules.security

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.util.UUID
import org.springframework.security.crypto.keygen.KeyGenerators

class AesStringEncryptorUnitTest : DescribeSpec(body = {
    val value = "thanksletter-setting"

    describe(name = "설정값 암호화") {
        context(name = "같은 키로 암호화한 값을 복호화하면") {
            it(name = "원래 값을 응답한다.") {
                val stringEncryptor = AesStringEncryptor(
                    password = UUID.randomUUID().toString(),
                    salt = KeyGenerators.string().generateKey()
                )
                val encryptedValue = stringEncryptor.encrypt(message = value)

                val decryptedValue = stringEncryptor.decrypt(encryptedMessage = encryptedValue)

                decryptedValue shouldBe value
            }
        }

        context(name = "같은 값을 두 번 암호화하면") {
            it(name = "서로 다른 암호문을 응답한다.") {
                val stringEncryptor = AesStringEncryptor(
                    password = UUID.randomUUID().toString(),
                    salt = KeyGenerators.string().generateKey()
                )

                val firstEncryptedValue = stringEncryptor.encrypt(message = value)
                val secondEncryptedValue = stringEncryptor.encrypt(message = value)

                firstEncryptedValue shouldNotBe secondEncryptedValue
            }
        }

        context(name = "다른 키로 복호화하면") {
            it(name = "IllegalStateException이 발생한다.") {
                val salt = KeyGenerators.string().generateKey()
                val encryptedValue = AesStringEncryptor(
                    password = UUID.randomUUID().toString(),
                    salt = salt
                ).encrypt(message = value)
                val otherStringEncryptor = AesStringEncryptor(
                    password = UUID.randomUUID().toString(),
                    salt = salt
                )

                shouldThrow<IllegalStateException> {
                    otherStringEncryptor.decrypt(encryptedMessage = encryptedValue)
                }
            }
        }

        context(name = "비밀번호가 비어 있으면") {
            it(name = "IllegalStateException이 발생한다.") {
                shouldThrow<IllegalStateException> {
                    AesStringEncryptor(
                        password = "",
                        salt = KeyGenerators.string().generateKey()
                    )
                }
            }
        }

        context(name = "salt가 16자리 이상의 16진수가 아니면") {
            it(name = "IllegalStateException이 발생한다.") {
                shouldThrow<IllegalStateException> {
                    AesStringEncryptor(
                        password = UUID.randomUUID().toString(),
                        salt = "not-hex"
                    )
                }
            }
        }
    }
})
