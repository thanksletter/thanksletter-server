package com.thanksletter.app.test.rollingpaper.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ALREADY_ROLLING_PAPER_MEMBER
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_HANDLED
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_ALREADY_SENT
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_INVITATION_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperInvitationCreateRequest
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationCommandSnippet.createRollingPaperInvitationAcceptHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationCommandSnippet.createRollingPaperInvitationCancelHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationCommandSnippet.createRollingPaperInvitationCreateHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationCommandSnippet.createRollingPaperInvitationDeclineHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 그룹 초대 문서화 테스트")
internal class RollingPaperInvitationCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val CREATE_PATH = "/api/rolling-papers/{rollingPaperId}/invitations"
        private const val ACCEPT_PATH = "/api/rolling-papers/invitations/{invitationSeq}/accept"
        private const val DECLINE_PATH = "/api/rolling-papers/invitations/{invitationSeq}/decline"
        private const val CANCEL_PATH = "/api/rolling-papers/{rollingPaperId}/invitations/{inviteeUserSeq}"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private const val INVITEE_USER_SEQ = 3L
        private const val INVITATION_SEQ = 1L
        private val CREATE_REQUEST = RollingPaperInvitationCreateRequest(inviteeUserSeq = 3L)
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var rollingPaperFacade: RollingPaperFacade

    @Autowired
    private lateinit var rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase

    @Test
    @DisplayName(value = "롤링 페이퍼 그룹 초대에 성공하면 201 응답을 받는다.")
    fun rollingPaperInvitationCreatedDocumentationTest() {
        every {
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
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
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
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
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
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
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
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
            rollingPaperInvitationCommandService.createRollingPaperInvitation(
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

    @Test
    @DisplayName(value = "롤링 페이퍼 그룹 초대 승인에 성공하면 204 응답을 받는다.")
    fun rollingPaperInvitationAcceptNoContentDocumentationTest() {
        every {
            rollingPaperFacade.acceptRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } just runs

        mockMvc.perform(post(ACCEPT_PATH, INVITATION_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperInvitationAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "다른 사용자가 받은 초대를 승인하면 403 응답을 받는다.")
    fun rollingPaperInvitationAcceptForbiddenDocumentationTest() {
        every {
            rollingPaperFacade.acceptRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 초대를 처리할 권한이 없습니다."
        )

        mockMvc.perform(post(ACCEPT_PATH, INVITATION_SEQ))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperInvitationAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 초대를 승인하면 404 응답을 받는다.")
    fun rollingPaperInvitationAcceptNotFoundDocumentationTest() {
        every {
            rollingPaperFacade.acceptRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_NOT_FOUND)

        mockMvc.perform(post(ACCEPT_PATH, INVITATION_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperInvitationAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 처리한 초대를 승인하면 409 응답을 받는다.")
    fun rollingPaperInvitationAcceptConflictDocumentationTest() {
        every {
            rollingPaperFacade.acceptRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_HANDLED)

        mockMvc.perform(post(ACCEPT_PATH, INVITATION_SEQ))
            .andExpect(status().isConflict)
            .andDo(createRollingPaperInvitationAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 그룹 초대 거절에 성공하면 204 응답을 받는다.")
    fun rollingPaperInvitationDeclineNoContentDocumentationTest() {
        every {
            rollingPaperFacade.declineRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } just runs

        mockMvc.perform(post(DECLINE_PATH, INVITATION_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperInvitationDeclineHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "다른 사용자가 받은 초대를 거절하면 403 응답을 받는다.")
    fun rollingPaperInvitationDeclineForbiddenDocumentationTest() {
        every {
            rollingPaperFacade.declineRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 초대를 처리할 권한이 없습니다."
        )

        mockMvc.perform(post(DECLINE_PATH, INVITATION_SEQ))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperInvitationDeclineHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 초대를 거절하면 404 응답을 받는다.")
    fun rollingPaperInvitationDeclineNotFoundDocumentationTest() {
        every {
            rollingPaperFacade.declineRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_NOT_FOUND)

        mockMvc.perform(post(DECLINE_PATH, INVITATION_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperInvitationDeclineHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 처리한 초대를 거절하면 409 응답을 받는다.")
    fun rollingPaperInvitationDeclineConflictDocumentationTest() {
        every {
            rollingPaperFacade.declineRollingPaperInvitation(
                tlUser = any(),
                invitationSeq = INVITATION_SEQ
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_HANDLED)

        mockMvc.perform(post(DECLINE_PATH, INVITATION_SEQ))
            .andExpect(status().isConflict)
            .andDo(createRollingPaperInvitationDeclineHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 그룹 초대 취소에 성공하면 204 응답을 받는다.")
    fun rollingPaperInvitationCancelNoContentDocumentationTest() {
        every {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = INVITEE_USER_SEQ
            )
        } just runs

        mockMvc.perform(delete(CANCEL_PATH, ROLLING_PAPER_ID, INVITEE_USER_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createRollingPaperInvitationCancelHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "초대를 보낸 멤버나 함께 쓰기를 만든 사람이 아닌 사용자가 초대를 취소하면 403 응답을 받는다.")
    fun rollingPaperInvitationCancelForbiddenDocumentationTest() {
        every {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = INVITEE_USER_SEQ
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 초대를 취소할 권한이 없습니다."
        )

        mockMvc.perform(delete(CANCEL_PATH, ROLLING_PAPER_ID, INVITEE_USER_SEQ))
            .andExpect(status().isForbidden)
            .andDo(createRollingPaperInvitationCancelHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "존재하지 않는 초대를 취소하면 404 응답을 받는다.")
    fun rollingPaperInvitationCancelNotFoundDocumentationTest() {
        every {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = INVITEE_USER_SEQ
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_NOT_FOUND)

        mockMvc.perform(delete(CANCEL_PATH, ROLLING_PAPER_ID, INVITEE_USER_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createRollingPaperInvitationCancelHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 처리한 초대를 취소하면 409 응답을 받는다.")
    fun rollingPaperInvitationCancelConflictDocumentationTest() {
        every {
            rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
                tlUser = any(),
                rollingPaperId = ROLLING_PAPER_ID,
                inviteeUserSeq = INVITEE_USER_SEQ
            )
        } throws RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_INVITATION_ALREADY_HANDLED)

        mockMvc.perform(delete(CANCEL_PATH, ROLLING_PAPER_ID, INVITEE_USER_SEQ))
            .andExpect(status().isConflict)
            .andDo(createRollingPaperInvitationCancelHandler(identifier = IDENTIFIER))
    }
}
