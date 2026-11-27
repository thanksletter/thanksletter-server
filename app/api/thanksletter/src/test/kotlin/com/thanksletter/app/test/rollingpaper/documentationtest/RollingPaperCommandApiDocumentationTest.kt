package com.thanksletter.app.test.rollingpaper.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperCommandApi
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperCreateRequest
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperCreateHandler
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.GROUP
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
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
@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 생성 문서화 테스트")
internal class RollingPaperCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val CREATE_PATH = "/api/rolling-papers"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private val GROUP_CREATE_REQUEST = RollingPaperCreateRequest(
            paperType = GROUP,
            title = "개발팀 송년회",
            description = null,
            backgroundColor = MINT,
            backgroundPattern = GRID,
            password = "1234"
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockkBean
    private lateinit var rollingPaperFacade: RollingPaperFacade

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
}
