package com.thanksletter.app.test.note.documentationtest

import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.query.NoteDraftResultDto
import com.thanksletter.app.core.note.application.dto.query.NotePhotoDto
import com.thanksletter.app.core.note.application.dto.query.NoteReceivedDetailResultDto
import com.thanksletter.app.core.note.application.dto.query.NoteSentDetailResultDto
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
import com.thanksletter.app.core.note.persistence.dto.NoteDraftSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createNoteDraftHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createNoteDraftSummariesHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createReceivedNoteDetailHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createReceivedNoteSearchHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createReceivedNoteSummariesHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createSentNoteDetailHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createSentNoteSearchHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createSentNoteSummariesHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createTrashNoteCountHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createTrashNoteSummariesHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteQuerySnippet.createUnreadReceivedNoteCountHandler
import io.mockk.every
import java.time.LocalDateTime
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 쪽지 조회 문서화 테스트")
internal class NoteQueryApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val RECEIVED_PATH = "/api/notes/received"
        private const val SENT_PATH = "/api/notes/sent"
        private const val DETAIL_PATH = "/api/notes/{noteSeq}"
        private const val SENT_DETAIL_PATH = "/api/notes/sent/{noteSeq}"
        private const val DRAFT_PATH = "/api/notes/drafts/{draftId}"
        private const val DRAFTS_PATH = "/api/notes/drafts"
        private val NOTE_DRAFT_SUMMARIES = listOf(
            NoteDraftSummaryDto(
                draftId = "615d7027-7dc2-49b7-a952-9e341fb39337",
                recipientUserSeq = 2L,
                recipientNickname = "민서",
                contentHead = "늘 도와줘서 고마워",
                savedAt = LocalDateTime.of(2026, 12, 5, 9, 0)
            ),
            NoteDraftSummaryDto(
                draftId = "7cd31c1b-787d-4691-9d24-7764b9a39015",
                recipientUserSeq = null,
                recipientNickname = null,
                contentHead = "",
                savedAt = LocalDateTime.of(2026, 12, 4, 9, 0)
            )
        )
        private val PHOTOS = listOf(
            NotePhotoDto(
                fileId = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b",
                url = "https://bucket.s3.ap-northeast-2.amazonaws.com/notes/0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b.jpg?X-Amz-Signature=signature"
            )
        )
        private val NOTE_DRAFT = NoteDraftDto(
            noteDraftSeq = 3L,
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337",
            recipientUserSeq = 2L,
            recipientNickname = "민서",
            content = "늘 도와줘서",
            signature = "지민",
            savedAt = LocalDateTime.of(2026, 12, 5, 9, 0)
        )
        private val SENT_NOTES = listOf(
            NoteSentSummaryDto(
                noteSeq = 15L,
                recipientUserSeq = 2L,
                recipientNickname = "민서",
                contentHead = "늘 도와줘서 고마워",
                sentAt = LocalDateTime.of(2026, 12, 5, 9, 0),
                readAt = null
            ),
            NoteSentSummaryDto(
                noteSeq = 14L,
                recipientUserSeq = 3L,
                recipientNickname = "서준",
                contentHead = "생일 축하해",
                sentAt = LocalDateTime.of(2026, 11, 20, 9, 0),
                readAt = LocalDateTime.of(2026, 11, 20, 10, 0)
            )
        )
        private const val NOTE_SEQ = 12L
        private val RECEIVED_DETAIL = NoteReceivedDetailDto(
            noteSeq = NOTE_SEQ,
            senderUserSeq = 2L,
            senderNickname = "민서",
            content = "늘 도와줘서 고마워",
            signature = "민서",
            receivedAt = LocalDateTime.of(2026, 12, 5, 9, 0),
            readAt = LocalDateTime.of(2026, 12, 5, 9, 30)
        )
        private val SENT_DETAIL = NoteSentDetailDto(
            noteSeq = NOTE_SEQ,
            recipientUserSeq = 2L,
            recipientNickname = "민서",
            content = "늘 도와줘서 고마워",
            signature = "지민",
            sentAt = LocalDateTime.of(2026, 12, 5, 9, 0),
            readAt = LocalDateTime.of(2026, 12, 5, 9, 30)
        )
        private val RECEIVED_NOTES = listOf(
            NoteReceivedSummaryDto(
                noteSeq = 12L,
                senderUserSeq = 2L,
                senderNickname = "민서",
                contentHead = "늘 도와줘서 고마워",
                hasPhoto = true,
                receivedAt = LocalDateTime.of(2026, 12, 5, 9, 0),
                readAt = null
            ),
            NoteReceivedSummaryDto(
                noteSeq = 11L,
                senderUserSeq = 3L,
                senderNickname = null,
                contentHead = "생일 축하해",
                hasPhoto = false,
                receivedAt = LocalDateTime.of(2026, 11, 20, 9, 0),
                readAt = LocalDateTime.of(2026, 11, 20, 10, 0)
            )
        )
        private const val TRASH_PATH = "/api/notes/trash"
        private val TRASH_NOTES = listOf(
            NoteTrashSummaryDto(
                noteSeq = 9L,
                senderUserSeq = 2L,
                senderNickname = "민서",
                recipientUserSeq = 1L,
                recipientNickname = "지민",
                contentHead = "늘 도와줘서 고마워",
                receivedAt = LocalDateTime.of(2026, 11, 5, 9, 0),
                trashedAt = LocalDateTime.of(2026, 12, 1, 9, 0)
            )
        )
    }

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var noteFacade: NoteFacade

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

    @Test
    @DisplayName(value = "보낸 쪽지 목록 조회에 성공하면 200 응답을 받는다.")
    fun sentNoteSummariesOkDocumentationTest() {
        every {
            noteQueryService.findSentNoteSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } returns SENT_NOTES

        mockMvc.perform(
            get(SENT_PATH)
                .param("index", "20")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andDo(createSentNoteSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 쪽지 검색에 성공하면 200 응답을 받는다.")
    fun receivedNoteSearchOkDocumentationTest() {
        every {
            noteQueryService.findReceivedNoteSummariesByKeywordAndCursor(
                tlUser = any(),
                keyword = "고마워",
                cursor = any()
            )
        } returns RECEIVED_NOTES

        mockMvc.perform(
            get("$RECEIVED_PATH/search")
                .param("keyword", " 고마워 ")
                .param("index", "20")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data[0].noteSeq").value(RECEIVED_NOTES[0].noteSeq))
            .andDo(createReceivedNoteSearchHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "보낸 쪽지 검색에 성공하면 200 응답을 받는다.")
    fun sentNoteSearchOkDocumentationTest() {
        every {
            noteQueryService.findSentNoteSummariesByKeywordAndCursor(
                tlUser = any(),
                keyword = "고마워",
                cursor = any()
            )
        } returns SENT_NOTES

        mockMvc.perform(
            get("$SENT_PATH/search")
                .param("keyword", " 고마워 ")
                .param("index", "20")
                .param("limit", "2")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data[0].noteSeq").value(SENT_NOTES[0].noteSeq))
            .andDo(createSentNoteSearchHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "휴지통 쪽지 목록 조회에 성공하면 200 응답을 받는다.")
    fun trashNoteSummariesOkDocumentationTest() {
        every {
            noteQueryService.findTrashNoteSummariesByCursor(
                tlUser = any(),
                cursor = any(),
                now = any()
            )
        } returns TRASH_NOTES

        mockMvc.perform(
            get(TRASH_PATH)
                .param("index", "20")
                .param("limit", "1")
        )
            .andExpect(status().isOk)
            .andDo(createTrashNoteSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "안 읽은 받은 쪽지 개수를 조회하면 200 응답을 받는다.")
    fun unreadReceivedNoteCountOkDocumentationTest() {
        every { noteQueryService.countUnreadReceivedNotes(tlUser = any()) } returns 21L

        mockMvc.perform(get("/api/notes/received/unread/count"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.unreadCount").value(21))
            .andDo(createUnreadReceivedNoteCountHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "휴지통 쪽지 전체 개수를 조회하면 200 응답을 받는다.")
    fun trashNoteCountOkDocumentationTest() {
        every { noteQueryService.countTrashNotes(tlUser = any(), now = any()) } returns 21L

        mockMvc.perform(get("$TRASH_PATH/count"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data.totalCount").value(21))
            .andDo(createTrashNoteCountHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "임시 저장한 쪽지 조회에 성공하면 200 응답을 받는다.")
    fun noteDraftOkDocumentationTest() {
        every {
            noteFacade.findNoteDraftByDraftId(
                tlUser = any(),
                draftId = any(),
                now = any()
            )
        } returns NoteDraftResultDto(
            draft = NOTE_DRAFT,
            photos = PHOTOS
        )

        mockMvc.perform(get(DRAFT_PATH, NOTE_DRAFT.draftId))
            .andExpect(status().isOk)
            .andDo(createNoteDraftHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "임시 저장한 쪽지를 찾을 수 없으면 404 응답을 받는다.")
    fun missingNoteDraftNotFoundDocumentationTest() {
        every {
            noteFacade.findNoteDraftByDraftId(
                tlUser = any(),
                draftId = any(),
                now = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_DRAFT_NOT_FOUND)

        mockMvc.perform(get(DRAFT_PATH, NOTE_DRAFT.draftId))
            .andExpect(status().isNotFound)
            .andDo(createNoteDraftHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "임시 저장한 쪽지 목록 조회에 성공하면 200 응답을 받는다.")
    fun noteDraftSummariesOkDocumentationTest() {
        every { noteQueryService.findNoteDraftSummaries(tlUser = any(), now = any()) } returns NOTE_DRAFT_SUMMARIES

        mockMvc.perform(get(DRAFTS_PATH))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.data[0].draftId").value("615d7027-7dc2-49b7-a952-9e341fb39337"))
            .andExpect(jsonPath("$.data[0].preview").value("늘 도와줘서 고마워"))
            .andDo(createNoteDraftSummariesHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 쪽지 상세 조회에 성공하면 200 응답을 받는다.")
    fun receivedNoteDetailOkDocumentationTest() {
        every {
            noteFacade.findReceivedNoteDetail(
                tlUser = any(),
                noteSeq = any(),
                now = any()
            )
        } returns NoteReceivedDetailResultDto(
            note = RECEIVED_DETAIL,
            photos = PHOTOS
        )

        mockMvc.perform(get(DETAIL_PATH, NOTE_SEQ))
            .andExpect(status().isOk)
            .andDo(createReceivedNoteDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 사람이 아닌 사용자가 쪽지를 상세 조회하면 404 응답을 받는다.")
    fun notRecipientNoteDetailNotFoundDocumentationTest() {
        every {
            noteFacade.findReceivedNoteDetail(
                tlUser = any(),
                noteSeq = any(),
                now = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(get(DETAIL_PATH, NOTE_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createReceivedNoteDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "보낸 쪽지 상세 조회에 성공하면 200 응답을 받는다.")
    fun sentNoteDetailOkDocumentationTest() {
        every {
            noteFacade.findSentNoteDetail(
                tlUser = any(),
                noteSeq = any(),
                now = any()
            )
        } returns NoteSentDetailResultDto(
            note = SENT_DETAIL,
            photos = PHOTOS
        )

        mockMvc.perform(get(SENT_DETAIL_PATH, NOTE_SEQ))
            .andExpect(status().isOk)
            .andDo(createSentNoteDetailHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "보낸 사람이 아닌 사용자가 쪽지를 보낸 쪽지 상세 조회하면 404 응답을 받는다.")
    fun notSenderNoteDetailNotFoundDocumentationTest() {
        every {
            noteFacade.findSentNoteDetail(
                tlUser = any(),
                noteSeq = any(),
                now = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(get(SENT_DETAIL_PATH, NOTE_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createSentNoteDetailHandler(identifier = IDENTIFIER))
    }
}
