package com.thanksletter.modules.api.log

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.fasterxml.jackson.databind.util.RawValue
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.INTERNAL_SERVER_ERROR
import com.thanksletter.modules.api.log
import com.thanksletter.modules.api.log.RequestLogAttributes.CODE_AND_MESSAGE_ATTRIBUTE
import com.thanksletter.modules.api.log.RequestLogAttributes.EXCEPTION_ATTRIBUTE
import com.thanksletter.modules.api.log.RequestLogAttributes.USER_SEQ_ATTRIBUTE
import com.thanksletter.support.log.LogField
import com.thanksletter.support.log.LogField.CLIENT
import com.thanksletter.support.log.LogField.CLIENT_IP
import com.thanksletter.support.log.LogField.CLIENT_REFERER
import com.thanksletter.support.log.LogField.ERROR
import com.thanksletter.support.log.LogField.ERROR_CODE
import com.thanksletter.support.log.LogField.ERROR_MESSAGE
import com.thanksletter.support.log.LogField.ERROR_STACK_TRACE
import com.thanksletter.support.log.LogField.REQUEST
import com.thanksletter.support.log.LogField.REQUEST_BODY
import com.thanksletter.support.log.LogField.REQUEST_ID
import com.thanksletter.support.log.LogField.REQUEST_PARAMS
import com.thanksletter.support.log.LogField.REQUEST_URI
import com.thanksletter.support.log.LogField.STATUS
import com.thanksletter.support.log.LogField.USER
import com.thanksletter.support.log.LogField.USER_SEQ
import io.kotest.assertions.assertSoftly
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotContain
import jakarta.servlet.FilterChain
import org.slf4j.MDC
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus.UPGRADE_REQUIRED
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE
import org.springframework.web.servlet.HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE

class RequestLogFilterUnitTest : DescribeSpec(body = {
    val filter = RequestLogFilter()
    val logger = log as Logger
    lateinit var appender: ListAppender<ILoggingEvent>
    lateinit var request: MockHttpServletRequest
    lateinit var response: MockHttpServletResponse

    beforeEach {
        appender = ListAppender()
        appender.start()
        logger.addAppender(appender)
        request = MockHttpServletRequest("POST", "/api/rolling-papers/shared/Ab12Cd34/join")
        request.setAttribute(BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/rolling-papers/shared/{shareToken}/join")
        request.setAttribute(URI_TEMPLATE_VARIABLES_ATTRIBUTE, mapOf("shareToken" to "Ab12Cd34"))
        response = MockHttpServletResponse()
    }

    afterEach {
        logger.detachAppender(appender)
    }

    fun findFields(): Map<String, Any?> {
        return appender.list.single().keyValuePairs.associate { it.key to it.value }
    }

    fun findGroup(field: LogField): Map<*, *> {
        return findFields()[field.fieldName] as Map<*, *>
    }

    describe(name = "요청 로그 기록") {
        context(name = "요청이 정상 처리되면") {
            it(name = "본문과 토큰을 마스킹한 로그를 한 건 기록한다.") {
                request.setContent("""{"password":"1234"}""".toByteArray())
                val chain = FilterChain { chainRequest, _ ->
                    chainRequest.inputStream.readAllBytes()
                    chainRequest.setAttribute(USER_SEQ_ATTRIBUTE, 7L)
                }

                filter.doFilter(request, response, chain)

                val fields = findFields()
                assertSoftly {
                    appender.list.single().level shouldBe Level.INFO
                    appender.list.single().message shouldBe "POST /api/rolling-papers/shared/{shareToken}/join"
                    findGroup(field = REQUEST)[REQUEST_URI.fieldName] shouldBe "/api/rolling-papers/shared/***/join"
                    findGroup(field = REQUEST)[REQUEST_BODY.fieldName].let { (it as RawValue).rawValue() } shouldBe """{"password":"***"}"""
                    fields[USER.fieldName] shouldBe mapOf(USER_SEQ.fieldName to 7L)
                    fields[STATUS.fieldName] shouldBe 200
                    fields.containsKey(ERROR.fieldName) shouldBe false
                }
            }

            it(name = "요청을 처리하는 동안에만 요청 번호를 유지한다.") {
                var requestId: String? = null
                val chain = FilterChain { _, _ -> requestId = MDC.get(REQUEST_ID.fieldName) }

                filter.doFilter(request, response, chain)

                assertSoftly {
                    requestId shouldNotBe null
                    appender.list.single().mdcPropertyMap[REQUEST_ID.fieldName] shouldBe requestId
                    MDC.get(REQUEST_ID.fieldName) shouldBe null
                }
            }
        }

        context(name = "주소에 변경되는 값이 존재하지 않으면") {
            it(name = "실제 주소를 중복으로 기록하지 않는다.") {
                val fixedRequest = MockHttpServletRequest("GET", "/api/users/me")
                fixedRequest.setAttribute(BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/users/me")

                filter.doFilter(fixedRequest, response) { _, _ -> }

                findGroup(field = REQUEST).containsKey(REQUEST_URI.fieldName) shouldBe false
            }
        }

        context(name = "로그인한 사용자를 확인하지 못하면") {
            it(name = "사용자 정보를 기록하지 않는다.") {
                filter.doFilter(request, response) { _, _ -> }

                findFields().containsKey(USER.fieldName) shouldBe false
            }
        }

        context(name = "요청 값이 올바르지 않으면") {
            it(name = "오류 코드와 응답 문구를 경고로 기록한다.") {
                val exception = IllegalArgumentException("secret-token")
                response.status = BAD_REQUEST.code
                request.setAttribute(CODE_AND_MESSAGE_ATTRIBUTE, BAD_REQUEST)
                request.setAttribute(EXCEPTION_ATTRIBUTE, exception)

                filter.doFilter(request, response) { _, _ -> }

                val error = findGroup(field = ERROR)
                assertSoftly {
                    appender.list.single().level shouldBe Level.WARN
                    error[ERROR_CODE.fieldName] shouldBe BAD_REQUEST.name
                    error[ERROR_MESSAGE.fieldName] shouldBe BAD_REQUEST.message
                    error.containsKey(ERROR_STACK_TRACE.fieldName) shouldBe false
                }
            }
        }

        context(name = "서버 오류 메시지에 토큰이 존재하면") {
            it(name = "토큰을 제외하고 오류로 기록한다.") {
                val exception = IllegalStateException("Duplicate entry 'secret-token'")
                response.status = INTERNAL_SERVER_ERROR.code
                request.setAttribute(CODE_AND_MESSAGE_ATTRIBUTE, INTERNAL_SERVER_ERROR)
                request.setAttribute(EXCEPTION_ATTRIBUTE, exception)

                filter.doFilter(request, response) { _, _ -> }

                val error = findGroup(field = ERROR)
                assertSoftly {
                    appender.list.single().level shouldBe Level.ERROR
                    appender.list.single().throwableProxy shouldBe null
                    error.containsKey(ERROR_STACK_TRACE.fieldName) shouldBe true
                    error.toString() shouldNotContain "secret-token"
                }
            }
        }

        context(name = "오류 정보 없이 실패 상태로 응답하면") {
            it(name = "상태 코드에 해당하는 오류를 기록한다.") {
                response.status = UPGRADE_REQUIRED.value()

                filter.doFilter(request, response) { _, _ -> }

                findGroup(field = ERROR) shouldBe mapOf(
                    ERROR_CODE.fieldName to UPGRADE_REQUIRED.name,
                    ERROR_MESSAGE.fieldName to UPGRADE_REQUIRED.reasonPhrase
                )
            }
        }

        context(name = "오류 정보 없이 403 상태로 응답하면") {
            it(name = "공통 오류 문구를 기록한다.") {
                response.status = FORBIDDEN.code

                filter.doFilter(request, response) { _, _ -> }

                findGroup(field = ERROR) shouldBe mapOf(
                    ERROR_CODE.fieldName to FORBIDDEN.name,
                    ERROR_MESSAGE.fieldName to FORBIDDEN.message
                )
            }
        }

        context(name = "처리하지 못한 예외가 발생하면") {
            it(name = "서버 오류로 기록하고 동일한 예외가 발생한다.") {
                val exception = IllegalStateException()
                val chain = FilterChain { _, _ -> throw exception }

                val thrown = shouldThrow<IllegalStateException> { filter.doFilter(request, response, chain) }

                assertSoftly {
                    thrown shouldBe exception
                    findFields()[STATUS.fieldName] shouldBe INTERNAL_SERVER_ERROR.code
                }
            }
        }

        context(name = "등록되지 않은 주소를 요청하면") {
            it(name = "토큰으로 추정되는 값만 마스킹한 주소를 기록한다.") {
                val unmatchedRequest = MockHttpServletRequest("GET", "/api/friend/12/Ab12Cd34")

                filter.doFilter(unmatchedRequest, response) { _, _ -> }

                findGroup(field = REQUEST)[REQUEST_URI.fieldName] shouldBe "/api/friend/12/***"
            }
        }

        context(name = "허용되지 않은 방식으로 ShortURL을 요청하면") {
            it(name = "ShortURL 코드를 마스킹한다.") {
                val shortUrlRequest = MockHttpServletRequest("POST", "/s/abcdefgh")

                filter.doFilter(shortUrlRequest, response) { _, _ -> }

                findGroup(field = REQUEST)[REQUEST_URI.fieldName] shouldBe "/***/***"
            }
        }

        context(name = "검색어를 입력하여 요청하면") {
            it(name = "검색어의 글자 수만 기록한다.") {
                request.setParameter("keyword", "고마워")

                filter.doFilter(request, response) { _, _ -> }

                findGroup(field = REQUEST)[REQUEST_PARAMS.fieldName] shouldBe mapOf("keyword" to "***(3자)")
            }
        }

        context(name = "폼 형식으로 요청하면") {
            it(name = "본문을 추가로 조회하지 않는다.") {
                request.contentType = "application/x-www-form-urlencoded"
                request.setParameter("title", "secret-title")

                filter.doFilter(request, response) { _, _ -> }

                findGroup(field = REQUEST).toString() shouldNotContain "secret-title"
            }
        }

        context(name = "웹 서버를 경유하여 요청하면") {
            it(name = "최초로 요청한 사용자의 IP 주소를 기록한다.") {
                request.addHeader("X-Forwarded-For", "203.0.113.10, 198.51.100.1, 10.0.0.1")

                filter.doFilter(request, response) { _, _ -> }

                findGroup(field = CLIENT)[CLIENT_IP.fieldName] shouldBe "203.0.113.10"
            }
        }

        context(name = "이전 페이지 주소에 토큰이 존재하면") {
            it(name = "사이트 주소만 기록한다.") {
                request.addHeader(HttpHeaders.REFERER, "https://web.example/s/Ab12Cd34?code=1")

                filter.doFilter(request, response) { _, _ -> }

                findGroup(field = CLIENT)[CLIENT_REFERER.fieldName] shouldBe "https://web.example"
            }
        }

        listOf("HTTPS://WEB.EXAMPLE:8443", "http://[2001:db8::1]:8080").forEach { origin ->
            context(name = "이전 페이지의 사이트 주소에 포트가 존재하면 - $origin") {
                it(name = "포트를 포함한 사이트 주소를 기록한다.") {
                    request.addHeader(HttpHeaders.REFERER, "$origin/s/Ab12Cd34")

                    filter.doFilter(request, response) { _, _ -> }

                    findGroup(field = CLIENT)[CLIENT_REFERER.fieldName] shouldBe origin
                }
            }
        }

        listOf(
            "/s/Ab12Cd34",
            "https://user:secret@web.example/s/Ab12Cd34",
            "https://web.example:secret/s/Ab12Cd34",
            "https://[secret]/s/Ab12Cd34"
        ).forEach { referer ->
            context(name = "이전 페이지 주소 형식이 올바르지 않으면 - $referer") {
                it(name = "이전 페이지 주소를 기록하지 않는다.") {
                    request.addHeader(HttpHeaders.REFERER, referer)

                    filter.doFilter(request, response) { _, _ -> }

                    findGroup(field = CLIENT).containsKey(CLIENT_REFERER.fieldName) shouldBe false
                }
            }
        }

        context(name = "상태 확인 요청이면") {
            it(name = "로그를 기록하지 않는다.") {
                val healthRequest = MockHttpServletRequest("GET", "/api/health")

                filter.doFilter(healthRequest, response) { _, _ -> }

                appender.list.shouldBeEmpty()
            }
        }

        context(name = "로그에 기록할 값을 조회하지 못하면") {
            it(name = "요청은 정상적으로 처리한다.") {
                val brokenRequest = object : MockHttpServletRequest("GET", "/api/friends") {
                    override fun getHeader(name: String): String? {
                        throw IllegalStateException()
                    }
                }

                filter.doFilter(brokenRequest, response) { _, _ -> }

                assertSoftly {
                    response.status shouldBe 200
                    appender.list shouldHaveSize 1
                }
            }
        }
    }
})
