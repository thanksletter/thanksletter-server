package com.thanksletter.app.test.rollingpaper.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperPostItDto
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperQueryApi
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperQuerySnippet.createRollingPaperDetailHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.YELLOW
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.M
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.GROUP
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
    controllers = [RollingPaperQueryApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        RollingPaperClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 조회 문서화 테스트")
internal class RollingPaperQueryApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val DETAIL_PATH = "/api/rolling-papers/{rollingPaperId}"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private val ROLLING_PAPER_DETAIL = RollingPaperDetailDto(
            rollingPaperId = ROLLING_PAPER_ID,
            paperType = GROUP,
            title = "개발팀 송년회",
            description = "한 해 고마웠어요",
            backgroundColor = MINT,
            backgroundPattern = GRID,
            postIts = listOf(
                RollingPaperPostItDto(
                    postItId = "aB3xK9pQ2m",
                    authorName = "지민",
                    content = "올해도 고마웠어",
                    colorCode = YELLOW,
                    displayStyle = NOTE,
                    textSize = M,
                    positionX = 100,
                    positionY = 120,
                    width = 220,
                    height = 140,
                    rotation = -3
                )
            )
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var rollingPaperQueryService: RollingPaperQueryUseCase

    @Test
    @DisplayName(value = "롤링 페이퍼 조회에 성공하면 200 응답을 받는다.")
    fun rollingPaperDetailOkDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUserSeq(
                rollingPaperId = any(),
                userSeq = any()
            )
        } returns ROLLING_PAPER_DETAIL

        mockMvc.perform(get(DETAIL_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isOk)
            .andDo(createRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 조회하면 403 응답을 받는다.")
    fun forbiddenRollingPaperDetailDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUserSeq(
                rollingPaperId = any(),
                userSeq = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
        )

        mockMvc.perform(get(DETAIL_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 롤링 페이퍼를 조회하면 404 응답을 받는다.")
    fun missingRollingPaperDetailNotFoundDocumentationTest() {
        every {
            rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUserSeq(
                rollingPaperId = any(),
                userSeq = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(get(DETAIL_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperDetailHandler(identifier = IDENTIFIER))
    }
}
