package com.thanksletter.app.test.rollingpaper.documentationtest

import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperPostItCommandApi
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItDeleteHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItRestoreHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@AutoConfigureRestDocs
@WebMvcTest(
    controllers = [RollingPaperPostItCommandApi::class],
    properties = ["cors.allowed-origins=https://client.thanksletter.com"]
)
@Import(
    value = [
        RollingPaperClientValidator::class,
        SecurityConfiguration::class
    ]
)
@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 포스트잇 삭제, 복구 문서화 테스트")
internal class RollingPaperPostItCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val DELETE_PATH = "/api/rolling-papers/post-its/{postItId}"
        private const val RESTORE_PATH = "/api/rolling-papers/post-its/{postItId}/restore"
        private const val POST_IT_ID = "aB3xK9pQ2m"
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @Test
    @DisplayName(value = "포스트잇 삭제에 성공하면 204 응답을 받는다.")
    fun postItDeleteNoContentDocumentationTest() {
        justRun { rollingPaperPostItCommandService.deleteRollingPaperPostIt(command = any()) }

        mockMvc.perform(delete(DELETE_PATH, POST_IT_ID))
            .andExpect(status().isNoContent)
            .andDo(createPostItDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 삭제하면 404 응답을 받는다.")
    fun missingPostItDeleteNotFoundDocumentationTest() {
        every { rollingPaperPostItCommandService.deleteRollingPaperPostIt(command = any()) } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)

        mockMvc.perform(delete(DELETE_PATH, POST_IT_ID))
            .andExpect(status().isNotFound)
            .andDo(createPostItDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 삭제하면 403 응답을 받는다.")
    fun forbiddenPostItDeleteDocumentationTest() {
        every { rollingPaperPostItCommandService.deleteRollingPaperPostIt(command = any()) } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "포스트잇을 삭제할 권한이 없습니다."
        )

        mockMvc.perform(delete(DELETE_PATH, POST_IT_ID))
            .andExpect(status().isForbidden)
            .andDo(createPostItDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "포스트잇 복구에 성공하면 204 응답을 받는다.")
    fun postItRestoreNoContentDocumentationTest() {
        justRun { rollingPaperPostItCommandService.restoreRollingPaperPostIt(command = any()) }

        mockMvc.perform(post(RESTORE_PATH, POST_IT_ID))
            .andExpect(status().isNoContent)
            .andDo(createPostItRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 복구하면 404 응답을 받는다.")
    fun missingPostItRestoreNotFoundDocumentationTest() {
        every { rollingPaperPostItCommandService.restoreRollingPaperPostIt(command = any()) } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)

        mockMvc.perform(post(RESTORE_PATH, POST_IT_ID))
            .andExpect(status().isNotFound)
            .andDo(createPostItRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 복구하면 403 응답을 받는다.")
    fun forbiddenPostItRestoreDocumentationTest() {
        every { rollingPaperPostItCommandService.restoreRollingPaperPostIt(command = any()) } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "포스트잇을 복구할 권한이 없습니다."
        )

        mockMvc.perform(post(RESTORE_PATH, POST_IT_ID))
            .andExpect(status().isForbidden)
            .andDo(createPostItRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "삭제한 지 10초가 지난 포스트잇을 복구하면 409 응답을 받는다.")
    fun expiredPostItRestoreDocumentationTest() {
        every { rollingPaperPostItCommandService.restoreRollingPaperPostIt(command = any()) } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_RESTORE_EXPIRED)

        mockMvc.perform(post(RESTORE_PATH, POST_IT_ID))
            .andExpect(status().isConflict)
            .andDo(createPostItRestoreHandler(identifier = IDENTIFIER))
    }
}
