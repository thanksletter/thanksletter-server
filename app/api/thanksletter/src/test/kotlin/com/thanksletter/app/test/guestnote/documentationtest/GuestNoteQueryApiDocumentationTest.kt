package com.thanksletter.app.test.guestnote.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.dto.query.GuestNotePreviewDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteSentSummaryDto
import com.thanksletter.app.test.guestnote.documentationtest.snippet.GuestNoteQuerySnippet.createGuestNotePreviewHandler
import com.thanksletter.app.test.guestnote.documentationtest.snippet.GuestNoteQuerySnippet.createSentGuestNoteSummariesHandler
import io.mockk.every
import java.time.LocalDateTime
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 비회원 쪽지 조회 문서화 테스트")
internal class GuestNoteQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val PREVIEW_PATH = "/api/guest-notes/{linkToken}/preview"
        private const val LINK_TOKEN = "aB3dE5fG7hJ9kL2mN4pQ6rS8tU0vW1xY"
        private val PREVIEW = GuestNotePreviewDto(
            senderNickname = "지민",
            senderProfileImageUrl = "https://image.example.com/sender.jpg"
        )
        private const val SENT_PATH = "/api/guest-notes/sent"
        private val SENT_GUEST_NOTES = listOf(
            GuestNoteSentSummaryDto(
                guestNoteSeq = 19L,
                linkToken = LINK_TOKEN,
                contentHead = "늘 도와줘서 고마워",
                sentAt = LocalDateTime.of(2026, 12, 23, 9, 0),
                expiresAt = LocalDateTime.of(2027, 1, 22, 9, 0)
            )
        )
    }

    @Autowired
    private lateinit var guestNoteQueryService: GuestNoteQueryUseCase

    @Test
    @DisplayName(value = "링크로 보낸 쪽지 목록 조회에 성공하면 200 응답을 받는다.")
    fun sentGuestNoteSummariesOkDocumentationTest() {
        every {
            guestNoteQueryService.findSentGuestNoteSummariesByCursor(
                tlUser = any(),
                cursor = any(),
                now = any()
            )
        } returns SENT_GUEST_NOTES

        mockMvc.perform(
            get(SENT_PATH)
                .param("index", "20")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data[0].guestNoteSeq").value(19))
            .andExpect(jsonPath("$.data[0].linkToken").value(LINK_TOKEN))
            .andExpect(jsonPath("$.data[0].preview").value("늘 도와줘서 고마워"))
            .andExpect(jsonPath("$.data[0].sentAt").value("2026-12-23T09:00:00Z"))
            .andExpect(jsonPath("$.data[0].expiresAt").value("2027-01-22T09:00:00Z"))
            .andDo(createSentGuestNoteSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "로그인 없이 비회원 쪽지 미리보기에 성공하면 200 응답을 받는다.")
    fun guestNotePreviewOkDocumentationTest() {
        every {
            guestNoteQueryService.findGuestNotePreviewByLinkToken(
                linkToken = LINK_TOKEN,
                now = any()
            )
        } returns PREVIEW

        mockMvc.perform(get(PREVIEW_PATH, LINK_TOKEN))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.senderNickname").value(PREVIEW.senderNickname))
            .andExpect(jsonPath("$.data.senderProfileImageUrl").value(PREVIEW.senderProfileImageUrl))
            .andExpect(jsonPath("$.data.content").doesNotExist())
            .andDo(createGuestNotePreviewHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없거나 열람 기간이 지난 비회원 쪽지를 미리 보면 404 응답을 받는다.")
    fun guestNotePreviewNotFoundDocumentationTest() {
        every {
            guestNoteQueryService.findGuestNotePreviewByLinkToken(
                linkToken = LINK_TOKEN,
                now = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)

        mockMvc.perform(get(PREVIEW_PATH, LINK_TOKEN))
            .andExpect(status().isNotFound)
            .andDo(createGuestNotePreviewHandler(identifier = IDENTIFIER))
    }
}
