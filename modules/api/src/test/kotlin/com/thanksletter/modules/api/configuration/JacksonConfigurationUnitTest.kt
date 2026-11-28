package com.thanksletter.modules.api.configuration

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.exc.InvalidFormatException
import com.thanksletter.modules.api.configuration.JacksonTestStatus.CLOSED
import com.thanksletter.modules.api.exception.GlobalExceptionHandler
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class JacksonConfigurationUnitTest : DescribeSpec(body = {
    fun createObjectMapper(): ObjectMapper {
        val builder = Jackson2ObjectMapperBuilder()
        JacksonConfiguration().enumNumberRejectionCustomizer().customize(builder)
        return builder.build()
    }

    fun createMockMvc(): MockMvc {
        val builder = Jackson2ObjectMapperBuilder()
        JacksonConfiguration().enumNumberRejectionCustomizer().customize(builder)
        val mockMvc = MockMvcBuilders.standaloneSetup(JacksonTestController())
            .setMessageConverters(MappingJackson2HttpMessageConverter(builder.build()))
            .setControllerAdvice(GlobalExceptionHandler())
            .build()
        return mockMvc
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

    describe(name = "요청 본문 enum 값 요청") {
        context(name = "enum 값을 숫자로 전달하면") {
            it(name = "400을 응답한다.") {
                val mockMvc = createMockMvc()

                mockMvc.perform(
                    post("/test/statuses")
                        .contentType(APPLICATION_JSON)
                        .content("{\"status\":0}")
                )
                    .andExpect(status().isBadRequest)
            }
        }

        context(name = "enum 값을 숫자 문자열로 전달하면") {
            it(name = "400을 응답한다.") {
                val mockMvc = createMockMvc()

                mockMvc.perform(
                    post("/test/statuses")
                        .contentType(APPLICATION_JSON)
                        .content("{\"status\":\"0\"}")
                )
                    .andExpect(status().isBadRequest)
            }
        }

        context(name = "enum 값을 이름으로 전달하면") {
            it(name = "204를 응답한다.") {
                val mockMvc = createMockMvc()

                mockMvc.perform(
                    post("/test/statuses")
                        .contentType(APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}")
                )
                    .andExpect(status().isNoContent)
            }
        }
    }
})
