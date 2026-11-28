package com.thanksletter.app.test.rollingpaper.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.ninjasquad.springmockk.MockkBean
import com.thanksletter.app.common.configuration.web.SecurityConfiguration
import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_ALREADY_REPORTED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperPostItFacade
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperClientValidator
import com.thanksletter.app.core.rollingpaper.presentation.RollingPaperPostItCommandApi
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItLayoutUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItReportRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItUpdateRequest
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItCreateHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItDeleteHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItLayoutUpdateHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItReportHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItRestoreHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createPostItUpdateHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperPostItCommandSnippet.createSharedPostItCreateHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.BLUE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor.PINK
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.NOTE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle.TEXT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItReportReason.ABUSE
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.L
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize.S
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.restdocs.AutoConfigureRestDocs
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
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
@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 포스트잇 작성, 수정, 삭제, 복구, 신고 문서화 테스트")
internal class RollingPaperPostItCommandApiDocumentationTest {

    companion object {
        private const val IDENTIFIER = "{class_name}/{method_name}"
        private const val DELETE_PATH = "/api/rolling-papers/post-its/{postItId}"
        private const val RESTORE_PATH = "/api/rolling-papers/post-its/{postItId}/restore"
        private const val POST_IT_ID = "aB3xK9pQ2m"
        private const val CREATE_PATH = "/api/rolling-papers/{rollingPaperId}/post-its"
        private const val SHARED_CREATE_PATH = "/api/rolling-papers/shared/{shareToken}/post-its"
        private const val SHARE_TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
        private const val UPDATE_PATH = "/api/rolling-papers/post-its/{postItId}"
        private val UPDATE_REQUEST = RollingPaperPostItUpdateRequest(
            content = "내년에도 잘 부탁해",
            colorCode = BLUE,
            displayStyle = TEXT,
            textSize = S,
            width = 300,
            height = 200
        )
        private const val LAYOUT_UPDATE_PATH = "/api/rolling-papers/post-its/{postItId}/layout"
        private val LAYOUT_UPDATE_REQUEST = RollingPaperPostItLayoutUpdateRequest(
            positionX = 240,
            positionY = 160,
            rotation = 10
        )
        private const val REPORT_PATH = "/api/rolling-papers/post-its/{postItId}/reports"
        private val REPORT_REQUEST = RollingPaperPostItReportRequest(
            reasonCode = ABUSE,
            detail = "욕설이 포함되어 있습니다."
        )
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private val CREATE_REQUEST = RollingPaperPostItCreateRequest(
            anonymous = false,
            authorName = "민서",
            content = "올해도 고마웠어",
            colorCode = PINK,
            displayStyle = NOTE,
            textSize = L,
            positionX = 120,
            positionY = 80,
            width = 220,
            height = 140,
            rotation = -5
        )
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockkBean
    private lateinit var rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase

    @MockkBean
    private lateinit var rollingPaperPostItFacade: RollingPaperPostItFacade

    @Test
    @DisplayName(value = "포스트잇 작성에 성공하면 201 응답을 받는다.")
    fun postItCreateCreatedDocumentationTest() {
        every {
            rollingPaperPostItFacade.createRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } returns POST_IT_ID

        mockMvc.perform(
            post(CREATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createPostItCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 포스트잇을 작성하면 403 응답을 받는다.")
    fun forbiddenPostItCreateDocumentationTest() {
        every {
            rollingPaperPostItFacade.createRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "포스트잇을 작성할 권한이 없습니다."
        )

        mockMvc.perform(
            post(CREATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createPostItCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 롤링 페이퍼에 포스트잇을 작성하면 404 응답을 받는다.")
    fun missingRollingPaperPostItCreateNotFoundDocumentationTest() {
        every {
            rollingPaperPostItFacade.createRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(
            post(CREATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createPostItCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "포스트잇 삭제에 성공하면 204 응답을 받는다.")
    fun postItDeleteNoContentDocumentationTest() {
        justRun {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(delete(DELETE_PATH, POST_IT_ID))
            .andExpect(status().isNoContent)
            .andDo(createPostItDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 삭제하면 404 응답을 받는다.")
    fun missingPostItDeleteNotFoundDocumentationTest() {
        every {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)

        mockMvc.perform(delete(DELETE_PATH, POST_IT_ID))
            .andExpect(status().isNotFound)
            .andDo(createPostItDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 삭제하면 403 응답을 받는다.")
    fun forbiddenPostItDeleteDocumentationTest() {
        every {
            rollingPaperPostItCommandService.deleteRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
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
        justRun {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(post(RESTORE_PATH, POST_IT_ID))
            .andExpect(status().isNoContent)
            .andDo(createPostItRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 포스트잇을 복구하면 404 응답을 받는다.")
    fun missingPostItRestoreNotFoundDocumentationTest() {
        every {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)

        mockMvc.perform(post(RESTORE_PATH, POST_IT_ID))
            .andExpect(status().isNotFound)
            .andDo(createPostItRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇을 복구하면 403 응답을 받는다.")
    fun forbiddenPostItRestoreDocumentationTest() {
        every {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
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
        every {
            rollingPaperPostItCommandService.restoreRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_RESTORE_EXPIRED)

        mockMvc.perform(post(RESTORE_PATH, POST_IT_ID))
            .andExpect(status().isConflict)
            .andDo(createPostItRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "포스트잇 수정에 성공하면 204 응답을 받는다.")
    fun postItUpdateNoContentDocumentationTest() {
        justRun {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(UPDATE_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(UPDATE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createPostItUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "작성자가 아닌 사용자가 포스트잇을 수정하면 403 응답을 받는다.")
    fun forbiddenPostItUpdateDocumentationTest() {
        every {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "포스트잇을 수정할 권한이 없습니다."
        )

        mockMvc.perform(
            put(UPDATE_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(UPDATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createPostItUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 포스트잇을 수정하면 404 응답을 받는다.")
    fun missingPostItUpdateNotFoundDocumentationTest() {
        every {
            rollingPaperPostItCommandService.updateRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)

        mockMvc.perform(
            put(UPDATE_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(UPDATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createPostItUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "포스트잇 배치 변경에 성공하면 204 응답을 받는다.")
    fun postItLayoutUpdateNoContentDocumentationTest() {
        justRun {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(LAYOUT_UPDATE_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LAYOUT_UPDATE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createPostItLayoutUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "권한이 없는 사용자가 포스트잇 배치를 변경하면 403 응답을 받는다.")
    fun forbiddenPostItLayoutUpdateDocumentationTest() {
        every {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "포스트잇 배치를 변경할 권한이 없습니다."
        )

        mockMvc.perform(
            put(LAYOUT_UPDATE_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LAYOUT_UPDATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createPostItLayoutUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 포스트잇의 배치를 변경하면 404 응답을 받는다.")
    fun missingPostItLayoutUpdateNotFoundDocumentationTest() {
        every {
            rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)

        mockMvc.perform(
            put(LAYOUT_UPDATE_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LAYOUT_UPDATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createPostItLayoutUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "포스트잇 신고에 성공하면 201 응답을 받는다.")
    fun postItReportCreatedDocumentationTest() {
        justRun {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            post(REPORT_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REPORT_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createPostItReportHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 조회할 권한이 없는 사용자가 포스트잇을 신고하면 403 응답을 받는다.")
    fun forbiddenPostItReportDocumentationTest() {
        every {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "포스트잇을 신고할 권한이 없습니다."
        )

        mockMvc.perform(
            post(REPORT_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REPORT_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createPostItReportHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 포스트잇을 신고하면 404 응답을 받는다.")
    fun missingPostItReportNotFoundDocumentationTest() {
        every {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)

        mockMvc.perform(
            post(REPORT_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REPORT_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createPostItReportHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 신고한 포스트잇을 다시 신고하면 409 응답을 받는다.")
    fun duplicatePostItReportConflictDocumentationTest() {
        every {
            rollingPaperPostItCommandService.reportRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = POST_IT_ALREADY_REPORTED)

        mockMvc.perform(
            post(REPORT_PATH, POST_IT_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REPORT_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createPostItReportHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크로 포스트잇 작성에 성공하면 201 응답을 받는다.")
    fun sharedPostItCreateCreatedDocumentationTest() {
        every {
            rollingPaperPostItFacade.createSharedRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } returns "aB3xK9pQ2m"

        mockMvc.perform(
            post(SHARED_CREATE_PATH, SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createSharedPostItCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 공유 링크로 포스트잇을 작성하면 403 응답을 받는다.")
    fun forbiddenSharedPostItCreateDocumentationTest() {
        every {
            rollingPaperPostItFacade.createSharedRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "포스트잇을 작성할 권한이 없습니다."
        )

        mockMvc.perform(
            post(SHARED_CREATE_PATH, SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createSharedPostItCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "재발급 전의 공유 링크로 작성하거나 공개를 중지한 나에게 받기에 주인이 아닌 사용자가 작성하면 404 응답을 받는다.")
    fun missingSharedPostItCreateNotFoundDocumentationTest() {
        every {
            rollingPaperPostItFacade.createSharedRollingPaperPostIt(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(
            post(SHARED_CREATE_PATH, SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createSharedPostItCreateHandler(identifier = IDENTIFIER))
    }
}
