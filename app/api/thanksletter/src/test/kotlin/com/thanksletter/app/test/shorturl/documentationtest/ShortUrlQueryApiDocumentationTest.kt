package com.thanksletter.app.test.shorturl.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.shorturl.application.ShortUrlQueryUseCase
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_NOT_FOUND
import com.thanksletter.app.core.shorturl.exception.ShortUrlTypeException
import com.thanksletter.app.core.shorturl.presentation.ShortUrlClientValidator
import com.thanksletter.app.core.shorturl.presentation.ShortUrlQueryApi
import com.thanksletter.app.test.shorturl.documentationtest.snippet.ShortUrlQuerySnippet.createShortUrlRedirectHandler
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [ShortUrlQueryApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        ShortUrlClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] ShortURL 이동 문서화 테스트")
internal class ShortUrlQueryApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val REDIRECT_PATH = "/s/{code}"
        private const val CODE = "aB3xK9pQ"
        private const val REDIRECT_URL = "https://client.thanksletter.com/friends/invitations/Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var shortUrlQueryService: ShortUrlQueryUseCase

    @Test
    @DisplayName(value = "ShortURL로 이동하면 302 응답과 화면 주소를 받는다.")
    fun shortUrlRedirectFoundDocumentationTest() {
        every { shortUrlQueryService.findRedirectUrlByCode(code = any()) } returns REDIRECT_URL

        mockMvc.perform(get(REDIRECT_PATH, CODE))
            .andExpect(status().isFound)
            .andExpect(header().string("Location", REDIRECT_URL))
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(header().string("Referrer-Policy", "no-referrer"))
            .andDo(createShortUrlRedirectHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 ShortURL로 이동하면 404 응답을 받는다.")
    fun missingShortUrlRedirectNotFoundDocumentationTest() {
        every { shortUrlQueryService.findRedirectUrlByCode(code = any()) } throws ShortUrlTypeException.from(codeAndMessage = SHORT_URL_NOT_FOUND)

        mockMvc.perform(get(REDIRECT_PATH, CODE))
            .andExpect(status().isNotFound)
            .andDo(createShortUrlRedirectHandler(identifier = IDENTIFIER))
    }
}
