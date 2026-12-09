package com.thanksletter.app.test.note.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNoteSendHandler
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 쪽지 발송 문서화 테스트")
internal class NoteCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val SEND_PATH = "/api/notes"
        private const val NOTE_SEQ = 10L
        private val SEND_REQUEST = NoteSendRequest(
            recipientUserSeq = 2L,
            content = "늘 도와줘서 고마워",
            signature = "지민"
        )
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Test
    @DisplayName(value = "쪽지 발송에 성공하면 201 응답을 받는다.")
    fun noteSendCreatedDocumentationTest() {
        every {
            noteCommandService.sendNote(
                tlUser = any(),
                command = any()
            )
        } returns NOTE_SEQ

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(SEND_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createNoteSendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자에게 쪽지를 보내면 403 응답을 받는다.")
    fun notFriendNoteSendForbiddenDocumentationTest() {
        every {
            noteCommandService.sendNote(
                tlUser = any(),
                command = any()
            )
        } throws CommonException.of(
            codeAndMessage = FORBIDDEN,
            detailMessage = "친구에게만 쪽지를 보낼 수 있습니다."
        )

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(SEND_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createNoteSendHandler(identifier = IDENTIFIER))
    }
}
