package com.thanksletter.app.test.rollingpaper.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperAnonymousParticipantFacade
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperAnonymousParticipantCommandApi
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperAnonymousJoinRequest
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperAnonymousParticipantCommandSnippet.createAnonymousJoinHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders.SET_COOKIE
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [RollingPaperAnonymousParticipantCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        RollingPaperClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 비회원 참여 문서화 테스트")
internal class RollingPaperAnonymousParticipantCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val JOIN_PATH = "/api/rolling-papers/{rollingPaperId}/anonymous-participants"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val ANONYMOUS_KEY = "aB3xK9pQ2maB3xK9pQ2maB3xK9pQ2maB3xK9pQ2mabc"
        private val JOIN_REQUEST = RollingPaperAnonymousJoinRequest(password = "1234")
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockkBean
    private lateinit var rollingPaperAnonymousParticipantFacade: RollingPaperAnonymousParticipantFacade

    @Test
    @DisplayName(value = "비회원 참여에 성공하면 204 응답과 익명 세션 쿠키를 받는다.")
    fun anonymousJoinNoContentDocumentationTest() {
        every { rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(command = any()) } returns ANONYMOUS_KEY

        mockMvc.perform(
            post(JOIN_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andExpect(header().string(SET_COOKIE, containsString("anonymous_key=$ANONYMOUS_KEY")))
            .andExpect(header().string(SET_COOKIE, containsString("HttpOnly")))
            .andExpect(header().string(SET_COOKIE, containsString("Secure")))
            .andDo(createAnonymousJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 비밀번호가 틀리면 403 응답을 받는다.")
    fun wrongPasswordAnonymousJoinForbiddenDocumentationTest() {
        every { rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(command = any()) } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 비밀번호가 올바르지 않습니다."
        )

        mockMvc.perform(
            post(JOIN_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createAnonymousJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 롤링 페이퍼에 참여하면 404 응답을 받는다.")
    fun missingRollingPaperAnonymousJoinNotFoundDocumentationTest() {
        every { rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(command = any()) } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(
            post(JOIN_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createAnonymousJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비밀번호를 5번 틀린 뒤 다시 참여하면 429 응답을 받는다.")
    fun passwordAttemptExceededAnonymousJoinDocumentationTest() {
        every { rollingPaperAnonymousParticipantFacade.joinAnonymousParticipant(command = any()) } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_PASSWORD_ATTEMPT_EXCEEDED)

        mockMvc.perform(
            post(JOIN_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createAnonymousJoinHandler(identifier = IDENTIFIER))
    }
}
