package com.thanksletter.app.test.guestnote.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptResultDto
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.application.dto.query.GuestNoteOpenResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_LOCKED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_SENDER_SELF
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteAcceptRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteOpenRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteSendRequest
import com.thanksletter.app.core.note.application.dto.query.NotePhotoDto
import com.thanksletter.app.test.guestnote.documentationtest.snippet.GuestNoteCommandSnippet.createGuestNoteAcceptHandler
import com.thanksletter.app.test.guestnote.documentationtest.snippet.GuestNoteCommandSnippet.createGuestNoteOpenHandler
import com.thanksletter.app.test.guestnote.documentationtest.snippet.GuestNoteCommandSnippet.createGuestNoteSendHandler
import com.thanksletter.app.test.guestnote.documentationtest.snippet.GuestNoteCommandSnippet.createSentGuestNoteDeleteHandler
import io.mockk.every
import io.mockk.justRun
import java.time.Instant
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 비회원 쪽지 작성 문서화 테스트")
internal class GuestNoteCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val SEND_PATH = "/api/guest-notes"
        private const val OPEN_PATH = "/api/guest-notes/{linkToken}/open"
        private const val ACCEPT_PATH = "/api/guest-notes/{linkToken}/accept"
        private const val SENT_PATH = "/api/guest-notes/sent/{guestNoteSeq}"
        private const val NOTE_SEQ = 20L
        private const val SENDER_USER_SEQ = 1L
        private const val GUEST_NOTE_SEQ = 10L
        private const val LINK_TOKEN = "aB3dE5fG7hJ9kL2mN4pQ6rS8tU0vW1xY"
        private val EXPIRES_AT: Instant = Instant.parse("2027-01-18T12:00:00Z")
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val OPEN_REQUEST = GuestNoteOpenRequest(password = "pass1234")
        private val ACCEPT_REQUEST = GuestNoteAcceptRequest(password = "pass1234")
        private val SEND_REQUEST = GuestNoteSendRequest(
            content = "늘 도와줘서 고마워",
            signature = "지민",
            password = "pass1234",
            fileIds = listOf("0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"),
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337"
        )
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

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
    @DisplayName(value = "비밀번호 없이 비회원 쪽지를 작성하면 201 응답을 받는다.")
    fun guestNoteSendWithoutPasswordDocumentationTest() {
        val request = SEND_REQUEST.copy(password = null)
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
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andDo(createGuestNoteSendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 받은 사람이 답장하기를 한 쪽지를 다시 작성하면 409 응답을 받는다.")
    fun guestNoteSendAlreadyAcceptedDocumentationTest() {
        every {
            guestNoteFacade.sendGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_ALREADY_ACCEPTED)

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(SEND_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createGuestNoteSendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "만료된 쪽지를 같은 임시 저장 식별자로 다시 작성하면 410 응답을 받는다.")
    fun guestNoteSendExpiredDocumentationTest() {
        every {
            guestNoteFacade.sendGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_EXPIRED)

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(SEND_REQUEST))
        )
            .andExpect(status().isGone)
            .andDo(createGuestNoteSendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비회원 쪽지 열람에 성공하면 200 응답을 받는다.")
    fun guestNoteOpenOkDocumentationTest() {
        every { guestNoteFacade.openGuestNote(command = any()) } returns GuestNoteOpenResultDto(
            senderNickname = "지민",
            content = "늘 도와줘서 고마워",
            signature = "지민",
            photos = listOf(
                NotePhotoDto(
                    fileId = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b",
                    url = "https://files.thanksletter.example/photo.png?signature=example"
                )
            ),
            sentAt = SENT_AT,
            expiresAt = EXPIRES_AT
        )

        mockMvc.perform(
            post(OPEN_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(OPEN_REQUEST))
        )
            .andExpect(status().isOk)
            .andDo(createGuestNoteOpenHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비밀번호가 틀리면 403 응답을 받는다.")
    fun guestNoteOpenPasswordMismatchDocumentationTest() {
        every { guestNoteFacade.openGuestNote(command = any()) } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH)

        mockMvc.perform(
            post(OPEN_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(OPEN_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createGuestNoteOpenHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없는 링크로 열람하면 404 응답을 받는다.")
    fun guestNoteOpenNotFoundDocumentationTest() {
        every { guestNoteFacade.openGuestNote(command = any()) } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)

        mockMvc.perform(
            post(OPEN_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(OPEN_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createGuestNoteOpenHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "만료된 링크로 열람하면 410 응답을 받는다.")
    fun guestNoteOpenExpiredDocumentationTest() {
        every { guestNoteFacade.openGuestNote(command = any()) } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_EXPIRED)

        mockMvc.perform(
            post(OPEN_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(OPEN_REQUEST))
        )
            .andExpect(status().isGone)
            .andDo(createGuestNoteOpenHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비밀번호를 5번 틀려 잠긴 쪽지를 열람하면 429 응답을 받는다.")
    fun guestNoteOpenLockedDocumentationTest() {
        every { guestNoteFacade.openGuestNote(command = any()) } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_LOCKED)

        mockMvc.perform(
            post(OPEN_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(OPEN_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createGuestNoteOpenHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비회원 쪽지 답장하기에 성공하면 200 응답을 받는다.")
    fun guestNoteAcceptOkDocumentationTest() {
        every {
            guestNoteFacade.acceptGuestNote(
                tlUser = any(),
                command = any()
            )
        } returns GuestNoteAcceptResultDto(
            noteSeq = NOTE_SEQ,
            senderUserSeq = SENDER_USER_SEQ,
            senderNickname = "지민"
        )

        mockMvc.perform(
            post(ACCEPT_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ACCEPT_REQUEST))
        )
            .andExpect(status().isOk)
            .andDo(createGuestNoteAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "답장하기에서 비밀번호가 틀리면 403 응답을 받는다.")
    fun guestNoteAcceptPasswordMismatchDocumentationTest() {
        every {
            guestNoteFacade.acceptGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH)

        mockMvc.perform(
            post(ACCEPT_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ACCEPT_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createGuestNoteAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "보낸 사람이 자기 쪽지에 답장하기를 하면 403 응답을 받는다.")
    fun guestNoteAcceptSenderSelfDocumentationTest() {
        every {
            guestNoteFacade.acceptGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_SENDER_SELF)

        mockMvc.perform(
            post(ACCEPT_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ACCEPT_REQUEST))
        )
            .andExpect(status().isForbidden)
            .andDo(createGuestNoteAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없는 링크로 답장하기를 하면 404 응답을 받는다.")
    fun guestNoteAcceptNotFoundDocumentationTest() {
        every {
            guestNoteFacade.acceptGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)

        mockMvc.perform(
            post(ACCEPT_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ACCEPT_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createGuestNoteAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "다른 사용자가 이미 받은 쪽지에 답장하기를 하면 409 응답을 받는다.")
    fun guestNoteAcceptAlreadyAcceptedDocumentationTest() {
        every {
            guestNoteFacade.acceptGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_ALREADY_ACCEPTED)

        mockMvc.perform(
            post(ACCEPT_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ACCEPT_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createGuestNoteAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "만료된 링크로 답장하기를 하면 410 응답을 받는다.")
    fun guestNoteAcceptExpiredDocumentationTest() {
        every {
            guestNoteFacade.acceptGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_EXPIRED)

        mockMvc.perform(
            post(ACCEPT_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ACCEPT_REQUEST))
        )
            .andExpect(status().isGone)
            .andDo(createGuestNoteAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "비밀번호를 5번 틀려 잠긴 쪽지에 답장하기를 하면 429 응답을 받는다.")
    fun guestNoteAcceptLockedDocumentationTest() {
        every {
            guestNoteFacade.acceptGuestNote(
                tlUser = any(),
                command = any()
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_LOCKED)

        mockMvc.perform(
            post(ACCEPT_PATH, LINK_TOKEN)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(ACCEPT_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createGuestNoteAcceptHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "링크로 보낸 쪽지 삭제에 성공하면 204 응답을 받는다.")
    fun sentGuestNoteDeleteNoContentDocumentationTest() {
        justRun {
            guestNoteCommandService.deleteSentGuestNote(
                tlUser = any(),
                guestNoteSeq = GUEST_NOTE_SEQ
            )
        }

        mockMvc.perform(delete(SENT_PATH, GUEST_NOTE_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createSentGuestNoteDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "없거나 다른 사용자가 보낸 쪽지를 삭제하면 404 응답을 받는다.")
    fun sentGuestNoteDeleteNotFoundDocumentationTest() {
        every {
            guestNoteCommandService.deleteSentGuestNote(
                tlUser = any(),
                guestNoteSeq = GUEST_NOTE_SEQ
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)

        mockMvc.perform(delete(SENT_PATH, GUEST_NOTE_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createSentGuestNoteDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 사람이 이미 답장하기를 한 쪽지를 삭제하면 409 응답을 받는다.")
    fun sentGuestNoteDeleteAlreadyAcceptedDocumentationTest() {
        every {
            guestNoteCommandService.deleteSentGuestNote(
                tlUser = any(),
                guestNoteSeq = GUEST_NOTE_SEQ
            )
        } throws GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_ALREADY_ACCEPTED)

        mockMvc.perform(delete(SENT_PATH, GUEST_NOTE_SEQ))
            .andExpect(status().isConflict)
            .andDo(createSentGuestNoteDeleteHandler(identifier = IDENTIFIER))
    }
}
