package com.thanksletter.app.test.shorturl.unittest

import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_NOT_FOUND
import com.thanksletter.app.core.shorturl.exception.ShortUrlTypeException
import com.thanksletter.app.core.shorturl.presentation.ShortUrlClientValidator
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ShortUrlClientValidatorUnitTest : DescribeSpec(body = {
    val validator = ShortUrlClientValidator()

    describe(name = "ShortURL 코드 검증") {
        context(name = "영문과 숫자 8자면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validateCode(code = "aB3xK9pQ")
                }
            }
        }

        context(name = "8자가 아니면") {
            it(name = "ShortUrlTypeException이 발생한다.") {
                val exception = shouldThrow<ShortUrlTypeException> {
                    validator.validateCode(code = "aB3xK9p")
                }

                exception.codeAndMessage shouldBe SHORT_URL_NOT_FOUND
            }
        }

        context(name = "영문, 숫자가 아닌 문자가 있으면") {
            it(name = "ShortUrlTypeException이 발생한다.") {
                val exception = shouldThrow<ShortUrlTypeException> {
                    validator.validateCode(code = "aB3x/9pQ")
                }

                exception.codeAndMessage shouldBe SHORT_URL_NOT_FOUND
            }
        }
    }
})
