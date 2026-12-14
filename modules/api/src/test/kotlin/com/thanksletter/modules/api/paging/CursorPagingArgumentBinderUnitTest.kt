package com.thanksletter.modules.api.paging

import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.springframework.core.MethodParameter
import org.springframework.web.context.request.NativeWebRequest

class CursorPagingArgumentBinderUnitTest : DescribeSpec(body = {
    val binder = CursorPagingArgumentBinder()
    val parameter = MethodParameter(
        CursorPagingTestController::class.java.getDeclaredMethod("findItems", Cursor::class.java),
        0
    )

    fun createWebRequest(parameters: Map<String, String>): NativeWebRequest {
        val webRequest = mockk<NativeWebRequest>()
        every { webRequest.getParameter(any()) } answers { parameters[firstArg()] }
        return webRequest
    }

    describe(name = "커서 페이징 요청 값 변환") {
        context(name = "다음 페이지 정보와 조회 개수가 없으면") {
            it(name = "다음 페이지 정보는 null, 조회 개수는 어노테이션의 기본값으로 생성한다.") {
                val webRequest = createWebRequest(parameters = emptyMap())

                val cursor = binder.resolveArgument(
                    parameter = parameter,
                    mavContainer = null,
                    webRequest = webRequest,
                    binderFactory = null
                )

                cursor shouldBe Cursor(
                    index = null,
                    limit = 20
                )
            }
        }

        context(name = "다음 페이지 정보와 조회 개수가 숫자이면") {
            it(name = "요청 값으로 생성한다.") {
                val webRequest = createWebRequest(parameters = mapOf("index" to "12", "limit" to "5"))

                val cursor = binder.resolveArgument(
                    parameter = parameter,
                    mavContainer = null,
                    webRequest = webRequest,
                    binderFactory = null
                )

                cursor shouldBe Cursor(
                    index = 12L,
                    limit = 5
                )
            }
        }

        context(name = "조회 개수가 최대 개수이면") {
            it(name = "요청 값으로 생성한다.") {
                val webRequest = createWebRequest(parameters = mapOf("limit" to "50"))

                val cursor = binder.resolveArgument(
                    parameter = parameter,
                    mavContainer = null,
                    webRequest = webRequest,
                    binderFactory = null
                )

                cursor shouldBe Cursor(
                    index = null,
                    limit = 50
                )
            }
        }

        context(name = "다음 페이지 정보가 숫자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val webRequest = createWebRequest(parameters = mapOf("index" to "abc"))

                val exception = shouldThrow<CommonException> {
                    binder.resolveArgument(
                        parameter = parameter,
                        mavContainer = null,
                        webRequest = webRequest,
                        binderFactory = null
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "다음 페이지 정보가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val webRequest = createWebRequest(parameters = mapOf("index" to "0"))

                val exception = shouldThrow<CommonException> {
                    binder.resolveArgument(
                        parameter = parameter,
                        mavContainer = null,
                        webRequest = webRequest,
                        binderFactory = null
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "다음 페이지 정보가 음수이면") {
            it(name = "CommonException이 발생한다.") {
                val webRequest = createWebRequest(parameters = mapOf("index" to "-1"))

                val exception = shouldThrow<CommonException> {
                    binder.resolveArgument(
                        parameter = parameter,
                        mavContainer = null,
                        webRequest = webRequest,
                        binderFactory = null
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "조회 개수가 숫자가 아니면") {
            it(name = "CommonException이 발생한다.") {
                val webRequest = createWebRequest(parameters = mapOf("limit" to "abc"))

                val exception = shouldThrow<CommonException> {
                    binder.resolveArgument(
                        parameter = parameter,
                        mavContainer = null,
                        webRequest = webRequest,
                        binderFactory = null
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "조회 개수가 0이면") {
            it(name = "CommonException이 발생한다.") {
                val webRequest = createWebRequest(parameters = mapOf("limit" to "0"))

                val exception = shouldThrow<CommonException> {
                    binder.resolveArgument(
                        parameter = parameter,
                        mavContainer = null,
                        webRequest = webRequest,
                        binderFactory = null
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }

        context(name = "조회 개수가 최대 개수보다 크면") {
            it(name = "CommonException이 발생한다.") {
                val webRequest = createWebRequest(parameters = mapOf("limit" to "51"))

                val exception = shouldThrow<CommonException> {
                    binder.resolveArgument(
                        parameter = parameter,
                        mavContainer = null,
                        webRequest = webRequest,
                        binderFactory = null
                    )
                }

                exception.codeAndMessage shouldBe BAD_REQUEST
            }
        }
    }
})
