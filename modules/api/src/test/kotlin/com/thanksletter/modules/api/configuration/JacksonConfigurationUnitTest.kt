package com.thanksletter.modules.api.configuration

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.exc.InvalidFormatException
import com.thanksletter.modules.api.configuration.JacksonTestStatus.CLOSED
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder

class JacksonConfigurationUnitTest : DescribeSpec(body = {
    fun createObjectMapper(): ObjectMapper {
        val builder = Jackson2ObjectMapperBuilder()
        JacksonConfiguration().enumNumberRejectionCustomizer().customize(builder)
        return builder.build()
    }

    describe(name = "요청 본문 enum 변환") {
        context(name = "enum 값을 숫자로 전달하면") {
            it(name = "InvalidFormatException이 발생한다.") {
                val objectMapper = createObjectMapper()

                shouldThrow<InvalidFormatException> {
                    objectMapper.readValue("0", JacksonTestStatus::class.java)
                }
            }
        }

        context(name = "enum 값을 문자열로 전달하면") {
            it(name = "같은 이름의 값으로 변환된다.") {
                val objectMapper = createObjectMapper()

                val status = objectMapper.readValue("\"CLOSED\"", JacksonTestStatus::class.java)

                status shouldBe CLOSED
            }
        }
    }
})
