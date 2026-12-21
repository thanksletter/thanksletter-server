package com.thanksletter.app.test.rollingpaper.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationQuerySnippet.createPendingRollingPaperInvitationsHandler
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationQuerySnippet.createReceivedRollingPaperInvitationSummariesHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 롤링 페이퍼 그룹 초대 목록 조회 문서화 테스트")
internal class RollingPaperInvitationQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val RECEIVED_PATH = "/api/rolling-papers/invitations/received"
        private const val PENDING_PATH = "/api/rolling-papers/{rollingPaperId}/invitations"
        private const val ROLLING_PAPER_ID = "rpAbc12345"
        private val PENDING_INVITEE_USER_SEQS = listOf(5L, 4L)
        private val INVITATION_SUMMARIES = listOf(
            RollingPaperInvitationSummaryDto(
                invitationSeq = 12L,
                rollingPaperId = "rpAbc12345",
                title = "클라이밍 모임",
                inviterUserSeq = 2L,
                inviterNickname = "민준",
                memberCount = 3L
            ),
            RollingPaperInvitationSummaryDto(
                invitationSeq = 11L,
                rollingPaperId = "rpDef12345",
                title = "영어 스터디",
                inviterUserSeq = 3L,
                inviterNickname = "서연",
                memberCount = 4L
            )
        )
    }

    @Autowired
    private lateinit var rollingPaperInvitationQueryService: RollingPaperInvitationQueryUseCase

    @Test
    @DisplayName(value = "받은 롤링 페이퍼 그룹 초대 목록 조회에 성공하면 200 응답을 받는다.")
    fun receivedRollingPaperInvitationSummariesOkDocumentationTest() {
        every {
            rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns INVITATION_SUMMARIES

        mockMvc.perform(
            get(RECEIVED_PATH)
                .param("index", "20")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andDo(createReceivedRollingPaperInvitationSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 수락 대기 초대 목록 조회에 성공하면 200 응답을 받는다.")
    fun pendingRollingPaperInvitationsOkDocumentationTest() {
        every {
            rollingPaperInvitationQueryService.findPendingRollingPaperInviteeUserSeqs(
                tlUser = any(),
                rollingPaperId = any()
            )
        } returns PENDING_INVITEE_USER_SEQS

        mockMvc.perform(get(PENDING_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.length()").value(PENDING_INVITEE_USER_SEQS.size))
            .andExpect(jsonPath("$.data[0].inviteeUserSeq").value(PENDING_INVITEE_USER_SEQS[0]))
            .andDo(createPendingRollingPaperInvitationsHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "함께 쓰기 멤버가 아닌 사용자가 수락 대기 초대 목록을 조회하면 403 응답을 받는다.")
    fun forbiddenPendingRollingPaperInvitationsDocumentationTest() {
        every {
            rollingPaperInvitationQueryService.findPendingRollingPaperInviteeUserSeqs(
                tlUser = any(),
                rollingPaperId = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "롤링 페이퍼 초대 목록을 조회할 권한이 없습니다."
        )

        mockMvc.perform(get(PENDING_PATH, ROLLING_PAPER_ID))
            .andExpect(status().isForbidden)
            .andDo(createPendingRollingPaperInvitationsHandler(identifier = IDENTIFIER))
    }
}
