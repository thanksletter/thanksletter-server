package com.thanksletter.app.test.user.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.user.application.UserBlockQueryUseCase
import com.thanksletter.app.core.user.persistence.dto.UserBlockSummaryDto
import com.thanksletter.app.core.user.presentation.UserBlockQueryApi
import com.thanksletter.app.core.user.presentation.UserClientValidator
import com.thanksletter.app.test.user.documentationtest.snippet.UserBlockQuerySnippet.createUserBlockSummariesHandler
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [UserBlockQueryApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        UserClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 사용자 차단 목록 조회 문서화 테스트")
internal class UserBlockQueryApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val SUMMARIES_PATH = "/api/users/blocks"
        private val USER_BLOCK_SUMMARIES = listOf(
            UserBlockSummaryDto(
                userBlockSeq = 12L,
                userSeq = 2L,
                nickname = "민서"
            ),
            UserBlockSummaryDto(
                userBlockSeq = 11L,
                userSeq = 3L,
                nickname = "서준"
            )
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var userBlockQueryService: UserBlockQueryUseCase

    @Test
    @DisplayName(value = "차단 목록 조회에 성공하면 200 응답을 받는다.")
    fun userBlockSummariesOkDocumentationTest() {
        every {
            userBlockQueryService.findUserBlockSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns USER_BLOCK_SUMMARIES

        mockMvc.perform(
            get(SUMMARIES_PATH)
                .param("index", "20")
                .param("limit", "1")
        )
            .andExpect(status().isOk)
            .andDo(createUserBlockSummariesHandler(identifier = IDENTIFIER))
    }
}
