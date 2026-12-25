package com.thanksletter.app.test.rollingpaper.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperShareFriendDto
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperShareLinkDto
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_UNDELETABLE
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_JOIN_LOCKED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_MEMBER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_PASSWORD_MISMATCH
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_RESTORE_EXPIRED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperJoinRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperLinkStatusUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperUpdateRequest
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperCreateHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperDeleteHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperJoinHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperLeaveHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperLinkStatusUpdateHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperMemberRemoveHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperRestoreHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperShareFriendHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperShareLinkIssueHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperShareTokenReissueHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperCommandSnippet.createRollingPaperUpdateHandler
import com.thanksletter.domain.rollingpaper.RollingPaperLinkStatus.CLOSED
import com.thanksletter.domain.rollingpaper.RollingPaperType.GROUP
import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.MINT
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.GRID
import io.mockk.every
import io.mockk.justRun
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 생성, 수정, 공유 링크 공개 상태 변경, 공유 링크 재발급, 삭제, 복구, 나가기, 멤버 내보내기, 공유 링크 친구 맺기 문서화 테스트")
internal class RollingPaperCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val CREATE_PATH = "/api/rolling-papers"
        private const val UPDATE_PATH = "/api/rolling-papers/{rollingPaperId}"
        private const val DELETE_PATH = "/api/rolling-papers/{rollingPaperId}"
        private const val RESTORE_PATH = "/api/rolling-papers/{rollingPaperId}/restore"
        private const val LEAVE_PATH = "/api/rolling-papers/{rollingPaperId}/leave"
        private const val JOIN_PATH = "/api/rolling-papers/shared/{shareToken}/join"
        private const val JOIN_SHARE_TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
        private val JOIN_REQUEST = RollingPaperJoinRequest(password = "1234")
        private const val SHARE_FRIEND_PATH = "/api/rolling-papers/shared/{shareToken}/friend"
        private val SHARE_FRIEND = RollingPaperShareFriendDto(
            friendAdded = true,
            ownerNickname = "민서"
        )
        private const val MEMBER_REMOVE_PATH = "/api/rolling-papers/{rollingPaperId}/members/{memberUserSeq}"
        private const val MEMBER_USER_SEQ = 3L
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val SHARE_TOKEN_REISSUE_PATH = "/api/rolling-papers/{rollingPaperId}/share-token"
        private const val SHARE_LINK_ISSUE_PATH = "/api/rolling-papers/{rollingPaperId}/share-link"
        private val SHARE_LINK = RollingPaperShareLinkDto(
            shareToken = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF",
            shortUrl = "https://tl.example/s/aB3xK9pQ"
        )
        private const val LINK_STATUS_UPDATE_PATH = "/api/rolling-papers/{rollingPaperId}/link-status"
        private val LINK_STATUS_UPDATE_REQUEST = RollingPaperLinkStatusUpdateRequest(linkStatus = CLOSED)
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
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var rollingPaperCommandService: RollingPaperCommandUseCase

    @Test
    @DisplayName(value = "함께 쓰기 롤링 페이퍼 생성에 성공하면 201 응답을 받는다.")
    fun groupRollingPaperCreateCreatedDocumentationTest() {
        every { rollingPaperCommandService.createRollingPaper(command = any()) } returns ROLLING_PAPER_ID

        mockMvc.perform(
            post(CREATE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(GROUP_CREATE_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createRollingPaperCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "나에게 받기 롤링 페이퍼가 이미 있으면 409 응답을 받는다.")
    fun personalRollingPaperCreateConflictDocumentationTest() {
        every { rollingPaperCommandService.createRollingPaper(command = any()) } throws RollingPaperTypeException.from(codeAndMessage = PERSONAL_ROLLING_PAPER_ALREADY_EXISTS)

        mockMvc.perform(
            post(CREATE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(GROUP_CREATE_REQUEST.copy(paperType = PERSONAL)))
        )
            .andExpect(status().isConflict)
            .andDo(createRollingPaperCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 수정에 성공하면 204 응답을 받는다.")
    fun rollingPaperUpdateNoContentDocumentationTest() {
        justRun {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = any(),
                command = any()
            )
        }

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
        every {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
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
        every {
            rollingPaperCommandService.updateRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(
            put(UPDATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(UPDATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 삭제에 성공하면 204 응답을 받는다.")
    fun rollingPaperDeleteNoContentDocumentationTest() {
        justRun {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(delete(DELETE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 삭제하면 403 응답을 받는다.")
    fun forbiddenRollingPaperDeleteDocumentationTest() {
        every {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 삭제할 권한이 없습니다."
        )

        mockMvc.perform(delete(DELETE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 삭제하면 404 응답을 받는다.")
    fun missingRollingPaperDeleteNotFoundDocumentationTest() {
        every {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(delete(DELETE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "나에게 받기를 삭제하면 409 응답을 받는다.")
    fun personalRollingPaperDeleteConflictDocumentationTest() {
        every {
            rollingPaperCommandService.deleteRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = PERSONAL_ROLLING_PAPER_UNDELETABLE)

        mockMvc.perform(delete(DELETE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isConflict)
            .andDo(createRollingPaperDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 복구에 성공하면 204 응답을 받는다.")
    fun rollingPaperRestoreNoContentDocumentationTest() {
        justRun {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(post(RESTORE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 복구하면 403 응답을 받는다.")
    fun forbiddenRollingPaperRestoreDocumentationTest() {
        every {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 복구할 권한이 없습니다."
        )

        mockMvc.perform(post(RESTORE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼를 복구하면 404 응답을 받는다.")
    fun missingRollingPaperRestoreNotFoundDocumentationTest() {
        every {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(post(RESTORE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "삭제한 지 30초가 지난 롤링 페이퍼를 복구하면 409 응답을 받는다.")
    fun expiredRollingPaperRestoreConflictDocumentationTest() {
        every {
            rollingPaperCommandService.restoreRollingPaper(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_RESTORE_EXPIRED)

        mockMvc.perform(post(RESTORE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isConflict)
            .andDo(createRollingPaperRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 나가기에 성공하면 204 응답을 받는다.")
    fun rollingPaperLeaveNoContentDocumentationTest() {
        justRun {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID
            )
        }

        mockMvc.perform(post(LEAVE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperLeaveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만든 사용자가 나가면 403 응답을 받는다.")
    fun ownerRollingPaperLeaveForbiddenDocumentationTest() {
        every {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼를 만든 사용자는 나갈 수 없습니다."
        )

        mockMvc.perform(post(LEAVE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperLeaveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼에서 나가면 404 응답을 받는다.")
    fun missingRollingPaperLeaveNotFoundDocumentationTest() {
        every {
            rollingPaperCommandService.leaveRollingPaper(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(post(LEAVE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperLeaveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 멤버 내보내기에 성공하면 204 응답을 받는다.")
    fun rollingPaperMemberRemoveNoContentDocumentationTest() {
        justRun {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = MEMBER_USER_SEQ
            )
        }

        mockMvc.perform(
            delete(
                MEMBER_REMOVE_PATH,
                ROLLING_PAPER_ID,
                MEMBER_USER_SEQ
            )
        )
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperMemberRemoveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 멤버를 내보내면 403 응답을 받는다.")
    fun forbiddenRollingPaperMemberRemoveDocumentationTest() {
        every {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = MEMBER_USER_SEQ
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 멤버를 내보낼 권한이 없습니다."
        )

        mockMvc.perform(
            delete(
                MEMBER_REMOVE_PATH,
                ROLLING_PAPER_ID,
                MEMBER_USER_SEQ
            )
        )
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperMemberRemoveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "멤버가 아닌 사용자를 내보내면 404 응답을 받는다.")
    fun missingRollingPaperMemberRemoveNotFoundDocumentationTest() {
        every {
            rollingPaperCommandService.removeRollingPaperMember(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID,
                memberUserSeq = MEMBER_USER_SEQ
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_MEMBER_NOT_FOUND)

        mockMvc.perform(
            delete(
                MEMBER_REMOVE_PATH,
                ROLLING_PAPER_ID,
                MEMBER_USER_SEQ
            )
        )
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperMemberRemoveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크 공개 상태 변경에 성공하면 204 응답을 받는다.")
    fun linkStatusUpdateNoContentDocumentationTest() {
        justRun {
            rollingPaperCommandService.updateRollingPaperLinkStatus(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(LINK_STATUS_UPDATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LINK_STATUS_UPDATE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperLinkStatusUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공유 링크 공개 상태를 변경하면 403 응답을 받는다.")
    fun forbiddenLinkStatusUpdateDocumentationTest() {
        every {
            rollingPaperCommandService.updateRollingPaperLinkStatus(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "공유 링크 공개 상태를 변경할 권한이 없습니다."
        )

        mockMvc.perform(
            put(LINK_STATUS_UPDATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LINK_STATUS_UPDATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperLinkStatusUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 롤링 페이퍼의 공유 링크 공개 상태를 변경하면 404 응답을 받는다.")
    fun missingRollingPaperLinkStatusUpdateNotFoundDocumentationTest() {
        every {
            rollingPaperCommandService.updateRollingPaperLinkStatus(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(
            put(LINK_STATUS_UPDATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(LINK_STATUS_UPDATE_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperLinkStatusUpdateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크 재발급에 성공하면 200 응답을 받는다.")
    fun shareTokenReissueOkDocumentationTest() {
        every {
            rollingPaperFacade.reissueRollingPaperShareLink(
                tlUser = any(),
                rollingPaperId = any()
            )
        } returns SHARE_LINK

        mockMvc.perform(post(SHARE_TOKEN_REISSUE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isOk)
            .andDo(createRollingPaperShareTokenReissueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공유 링크를 재발급하면 403 응답을 받는다.")
    fun forbiddenShareTokenReissueDocumentationTest() {
        every {
            rollingPaperFacade.reissueRollingPaperShareLink(
                tlUser = any(),
                rollingPaperId = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "공유 링크를 재발급할 권한이 없습니다."
        )

        mockMvc.perform(post(SHARE_TOKEN_REISSUE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperShareTokenReissueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않거나 삭제된 롤링 페이퍼의 공유 링크를 재발급하면 404 응답을 받는다.")
    fun missingRollingPaperShareTokenReissueNotFoundDocumentationTest() {
        every {
            rollingPaperFacade.reissueRollingPaperShareLink(
                tlUser = any(),
                rollingPaperId = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(post(SHARE_TOKEN_REISSUE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperShareTokenReissueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크 ShortURL 발급에 성공하면 200 응답을 받는다.")
    fun shareLinkIssueOkDocumentationTest() {
        every {
            rollingPaperFacade.issueRollingPaperShareLink(
                tlUser = any(),
                rollingPaperId = any()
            )
        } returns SHARE_LINK

        mockMvc.perform(post(SHARE_LINK_ISSUE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isOk)
            .andDo(createRollingPaperShareLinkIssueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼를 만들지 않은 사용자가 공유 링크 ShortURL을 발급하면 403 응답을 받는다.")
    fun forbiddenShareLinkIssueDocumentationTest() {
        every {
            rollingPaperFacade.issueRollingPaperShareLink(
                tlUser = any(),
                rollingPaperId = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "공유 링크를 조회할 권한이 없습니다."
        )

        mockMvc.perform(post(SHARE_LINK_ISSUE_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperShareLinkIssueHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크로 함께 쓰기 참여에 성공하면 200 응답을 받는다.")
    fun rollingPaperJoinOkDocumentationTest() {
        every {
            rollingPaperFacade.joinRollingPaperByShareToken(
                tlUser = any(),
                command = any()
            )
        } returns ROLLING_PAPER_ID

        mockMvc.perform(
            post(JOIN_PATH, JOIN_SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isOk)
            .andDo(createRollingPaperJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비밀번호가 일치하지 않으면 403 응답을 받는다.")
    fun wrongPasswordRollingPaperJoinForbiddenDocumentationTest() {
        every {
            rollingPaperFacade.joinRollingPaperByShareToken(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_PASSWORD_MISMATCH)

        mockMvc.perform(
            post(JOIN_PATH, JOIN_SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내보낸 멤버가 공유 링크로 참여하면 403 응답을 받는다.")
    fun removedMemberRollingPaperJoinForbiddenDocumentationTest() {
        every {
            rollingPaperFacade.joinRollingPaperByShareToken(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "내보낸 멤버는 롤링 페이퍼를 만든 사용자의 초대를 받아야 다시 참여할 수 있습니다."
        )

        mockMvc.perform(
            post(JOIN_PATH, JOIN_SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비밀번호를 여러 번 틀려 참여가 잠겼으면 429 응답을 받는다.")
    fun lockedRollingPaperJoinTooManyRequestsDocumentationTest() {
        every {
            rollingPaperFacade.joinRollingPaperByShareToken(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_JOIN_LOCKED)

        mockMvc.perform(
            post(JOIN_PATH, JOIN_SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createRollingPaperJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "나에게 받기나 공개를 중지한 함께 쓰기 공유 링크로 참여하면 404 응답을 받는다.")
    fun missingRollingPaperJoinNotFoundDocumentationTest() {
        every {
            rollingPaperFacade.joinRollingPaperByShareToken(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(
            post(JOIN_PATH, JOIN_SHARE_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(JOIN_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperJoinHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "공유 링크로 친구 맺기에 성공하면 200 응답을 받는다.")
    fun rollingPaperShareFriendOkDocumentationTest() {
        every {
            rollingPaperFacade.createFriendByShareToken(
                tlUser = any(),
                shareToken = JOIN_SHARE_TOKEN
            )
        } returns SHARE_FRIEND

        mockMvc.perform(post(SHARE_FRIEND_PATH, JOIN_SHARE_TOKEN))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.friendAdded").value(SHARE_FRIEND.friendAdded))
            .andExpect(jsonPath("$.data.ownerNickname").value(SHARE_FRIEND.ownerNickname))
            .andDo(createRollingPaperShareFriendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없거나 공개를 중지한 공유 링크로 친구를 맺으면 404 응답을 받는다.")
    fun missingRollingPaperShareFriendNotFoundDocumentationTest() {
        every {
            rollingPaperFacade.createFriendByShareToken(
                tlUser = any(),
                shareToken = JOIN_SHARE_TOKEN
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)

        mockMvc.perform(post(SHARE_FRIEND_PATH, JOIN_SHARE_TOKEN))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperShareFriendHandler(identifier = IDENTIFIER))
    }
}
