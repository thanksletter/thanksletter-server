package com.thanksletter.app.test.rollingpaper.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ALREADY_ROLLING_PAPER_MEMBER
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_SENT
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperInvitationCreateRequest
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationCommandSnippet.createRollingPaperInvitationCreateHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 그룹 초대 문서화 테스트")
internal class RollingPaperInvitationCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val CREATE_PATH = "/api/rolling-papers/{rollingPaperId}/invitations"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val INVITATION_SEQ = 1L
        private val CREATE_REQUEST = RollingPaperInvitationCreateRequest(inviteeUserSeq = 3L)
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Test
    @DisplayName(value = "롤링 페이퍼 그룹 초대에 성공하면 201 응답을 받는다.")
    fun rollingPaperInvitationCreatedDocumentationTest() {
        every {
            rollingPaperFacade.createRollingPaperInvitation(
                tlUser = any(),
                command = any()
            )
        } returns INVITATION_SEQ

        mockMvc.perform(
            post(CREATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createRollingPaperInvitationCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자를 초대하면 403 응답을 받는다.")
    fun nonFriendRollingPaperInvitationForbiddenDocumentationTest() {
        every {
            rollingPaperFacade.createRollingPaperInvitation(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "친구만 초대할 수 있습니다."
        )

        mockMvc.perform(
            post(CREATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperInvitationCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 롤링 페이퍼에서 초대하면 404 응답을 받는다.")
    fun missingRollingPaperInvitationNotFoundDocumentationTest() {
        every {
            rollingPaperFacade.createRollingPaperInvitation(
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
            .andDo(createRollingPaperInvitationCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 멤버인 친구를 초대하면 409 응답을 받는다.")
    fun alreadyMemberRollingPaperInvitationConflictDocumentationTest() {
        every {
            rollingPaperFacade.createRollingPaperInvitation(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ALREADY_ROLLING_PAPER_MEMBER)

        mockMvc.perform(
            post(CREATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createRollingPaperInvitationCreateHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "대기 중인 초대가 있는 친구를 초대하면 409 응답을 받는다.")
    fun pendingRollingPaperInvitationConflictDocumentationTest() {
        every {
            rollingPaperFacade.createRollingPaperInvitation(
                tlUser = any(),
                command = any()
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_SENT)

        mockMvc.perform(
            post(CREATE_PATH, ROLLING_PAPER_ID)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(CREATE_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createRollingPaperInvitationCreateHandler(identifier = IDENTIFIER))
    }
}
