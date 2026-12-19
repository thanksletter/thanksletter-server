package com.thanksletter.app.test.guestnote.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteSendRequest
import com.thanksletter.app.test.guestnote.documentationtest.snippet.GuestNoteCommandSnippet.createGuestNoteSendHandler
import io.mockk.every
import java.time.Instant
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 비회원 쪽지 작성 문서화 테스트")
internal class GuestNoteCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val SEND_PATH = "/api/guest-notes"
        private const val GUEST_NOTE_SEQ = 10L
        private const val LINK_TOKEN = "aB3dE5fG7hJ9kL2mN4pQ6rS8tU0vW1xY"
        private val EXPIRES_AT: Instant = Instant.parse("2027-01-18T12:00:00Z")
        private val SEND_REQUEST = GuestNoteSendRequest(
            content = "늘 도와줘서 고마워",
            signature = "지민",
            password = "pass1234",
            fileIds = listOf("0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b")
        )
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Test
    @DisplayName(value = "비회원 쪽지 작성에 성공하면 201 응답을 받는다.")
    fun guestNoteSendCreatedDocumentationTest() {
        every {
            guestNoteFacade.sendGuestNote(
                tlUser = any(),
                command = any()
            )
        } returns GuestNoteSendResultDto(
            guestNoteSeq = GUEST_NOTE_SEQ,
            linkToken = LINK_TOKEN,
            expiresAt = EXPIRES_AT
        )

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(SEND_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createGuestNoteSendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비밀번호 없이 비회원 쪽지를 작성하면 400 응답을 받는다.")
    fun guestNoteSendBadRequestDocumentationTest() {
        val request = SEND_REQUEST.copy(password = null)

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isBadRequest)
            .andDo(createGuestNoteSendHandler(identifier = IDENTIFIER))
    }
}
