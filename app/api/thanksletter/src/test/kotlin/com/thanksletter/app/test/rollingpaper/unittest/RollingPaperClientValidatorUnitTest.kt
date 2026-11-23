package com.thanksletter.app.test.rollingpaper.unittest

import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.INVALID_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class RollingPaperClientValidatorUnitTest : DescribeSpec(body = {
    val validator = RollingPaperClientValidator()

    describe(name = "포스트잇 아이디 형식 검증") {
        context(name = "영문 대소문자와 숫자 10자면") {
            it(name = "예외가 발생하지 않는다.") {
                shouldNotThrowAny {
                    validator.validatePostItId(postItId = "aB3xK9pQ2m")
                }
            }
        }

        context(name = "10자보다 짧으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validatePostItId(postItId = "aB3xK9pQ2")
                }

                exception.codeAndMessage shouldBe INVALID_REQUEST
            }
        }

        context(name = "10자보다 길면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validatePostItId(postItId = "aB3xK9pQ2mZ")
                }

                exception.codeAndMessage shouldBe INVALID_REQUEST
            }
        }

        context(name = "영문과 숫자가 아닌 문자가 있으면") {
            it(name = "CommonException이 발생한다.") {
                val exception = shouldThrow<CommonException> {
                    validator.validatePostItId(postItId = "aB3xK9pQ2-")
                }

                exception.codeAndMessage shouldBe INVALID_REQUEST
            }
        }
    }
})
