package com.thanksletter.app.test.rollingpaper.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCommandApi
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperUpdateRequest
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperCreateHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperUpdateHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.GROUP
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [RollingPaperCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        RollingPaperClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 생성, 수정 문서화 테스트")
internal class RollingPaperCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val CREATE_PATH = "/api/rolling-papers"
        private const val UPDATE_PATH = "/api/rolling-papers/{rollingPaperId}"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private val GROUP_CREATE_REQUEST = RollingPaperCreateRequest(
            paperType = GROUP,
            title = "개발팀 송년회",
            description = null,
            backgroundColor = MINT,
            backgroundPattern = GRID,
            password = "1234"
        )
        private val UPDATE_REQUEST = RollingPaperUpdateRequest(
            title = "개발팀 송년회",
            description = "한 해 고마웠어요",
            backgroundColor = MINT,
            backgroundPattern = GRID
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockkBean
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @MockkBean
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼 생성에 성공하면 201 응답을 받는다.")
    fun groupRollingPaperCreateCreatedDocumentationTest() {
        every { rollingPaperFacade.createRollingPaper(command = any()) } returns ROLLING_PAPER_ID

        mockMvc.perform(
            post(CREATE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(GROUP_CREATE_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createRollingPaperCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 수정에 성공하면 204 응답을 받는다.")
    fun rollingPaperUpdateNoContentDocumentationTest() {
        justRun { rollingPaperCommandService.updateRollingPaper(command = any()) }

        mockMvc.perform(
            put(UPDATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(UPDATE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 수정하면 403 응답을 받는다.")
    fun forbiddenRollingPaperUpdateDocumentationTest() {
        every { rollingPaperCommandService.updateRollingPaper(command = any()) } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 수정할 권한이 없습니다."
        )

        mockMvc.perform(
            put(UPDATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(UPDATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 수정하면 404 응답을 받는다.")
    fun missingRollingPaperUpdateNotFoundDocumentationTest() {
        every { rollingPaperCommandService.updateRollingPaper(command = any()) } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(
            put(UPDATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(UPDATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperUpdateHandler(identifier = IDENTIFIER))
    }
}
