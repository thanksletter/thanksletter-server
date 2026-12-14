package com.thanksletter.app.test.note.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createReceivedNoteSummariesHandler
import io.mockk.every
import java.time.LocalDateTime
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 쪽지 조회 문서화 테스트")
internal class NoteQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val RECEIVED_PATH = "/api/notes/received"
        private val RECEIVED_NOTES = listOf(
            NoteReceivedSummaryDto(
                noteSeq = 12L,
                senderUserSeq = 2L,
                senderNickname = "민서",
                contentHead = "늘 도와줘서 고마워",
                receivedAt = LocalDateTime.of(2026, 12, 5, 9, 0),
                readAt = null
            ),
            NoteReceivedSummaryDto(
                noteSeq = 11L,
                senderUserSeq = 3L,
                senderNickname = null,
                contentHead = "생일 축하해",
                receivedAt = LocalDateTime.of(2026, 11, 20, 9, 0),
                readAt = LocalDateTime.of(2026, 11, 20, 10, 0)
            )
        )
    }

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Test
    @DisplayName(value = "받은 쪽지 목록 조회에 성공하면 200 응답을 받는다.")
    fun receivedNoteSummariesOkDocumentationTest() {
        every {
            noteQueryService.findReceivedNoteSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns RECEIVED_NOTES

        mockMvc.perform(
            get(RECEIVED_PATH)
                .param("index", "20")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andDo(createReceivedNoteSummariesHandler(identifier = IDENTIFIER))
    }
}
