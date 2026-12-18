package com.thanksletter.app.test.rollingpaper.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperInvitationSummaryDto
import com.thanksletter.app.test.rollingpaper.documentationtest.snippet.RollingPaperInvitationQuerySnippet.createReceivedRollingPaperInvitationSummariesHandler
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 받은 롤링 페이퍼 그룹 초대 목록 조회 문서화 테스트")
internal class RollingPaperInvitationQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val RECEIVED_PATH = "/api/rolling-papers/invitations/received"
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
}
