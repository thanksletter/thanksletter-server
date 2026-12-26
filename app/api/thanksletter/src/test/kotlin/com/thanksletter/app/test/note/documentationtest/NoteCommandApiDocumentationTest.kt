package com.thanksletter.app.test.note.documentationtest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.app.common.DocumentationTestBase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_LIMIT_EXCEEDED
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadDto
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_REPORTED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_SEND_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.app.core.note.presentation.request.NoteDraftSaveRequest
import com.thanksletter.app.core.note.presentation.request.NotePhotoUploadRequest
import com.thanksletter.app.core.note.presentation.request.NotePhotoUploadsRequest
import com.thanksletter.app.core.note.presentation.request.NoteReportRequest
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.app.core.note.presentation.request.NoteSeqsRequest
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createEmptyTrashHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNoteDraftDeleteHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNoteDraftSaveHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNotePermanentDeleteHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNotePhotoUploadHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNoteReportHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNoteRestoreHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createNoteSendHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createReceivedNoteReadHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createReceivedNoteRemoveHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createReceivedNoteUnreadHandler
import com.thanksletter.app.test.note.documentationtest.snippet.NoteCommandSnippet.createSentNoteRemoveHandler
import com.thanksletter.domain.note.NoteReportReason.ETC
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import io.mockk.every
import io.mockk.justRun
import java.time.Instant
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post
import org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@DisplayName(value = "[DocumentationTest] 쪽지 발송, 사진 업로드 주소 발급, 읽음 처리, 삭제, 복원, 영구 삭제, 휴지통 비우기, 임시 저장, 신고 문서화 테스트")
internal class NoteCommandApiDocumentationTest : DocumentationTestBase() {

    companion object {
        private const val SEND_PATH = "/api/notes"
        private const val READ_PATH = "/api/notes/{noteSeq}/read"
        private const val UNREAD_PATH = "/api/notes/{noteSeq}/unread"
        private const val PHOTO_UPLOAD_PATH = "/api/notes/photos/upload-urls"
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private val PHOTO_UPLOADS_REQUEST = NotePhotoUploadsRequest(
            photos = listOf(
                NotePhotoUploadRequest(
                    contentType = "image/jpeg",
                    fileSize = 2_048_000L
                )
            )
        )
        private val PHOTO_UPLOADS = listOf(
            NotePhotoUploadDto(
                fileId = FILE_ID,
                objectKey = "notes/$FILE_ID.jpg",
                uploadUrl = "https://bucket.s3.ap-northeast-2.amazonaws.com/notes/$FILE_ID.jpg?X-Amz-Signature=signature",
                expiresAt = Instant.parse("2026-12-06T12:05:00Z")
            )
        )
        private const val NOTE_SEQ = 10L
        private const val DRAFT_PATH = "/api/notes/draft"
        private const val DRAFT_DELETE_PATH = "/api/notes/drafts/{draftId}"
        private const val REPORT_PATH = "/api/notes/{noteSeq}/reports"
        private val REPORT_REQUEST = NoteReportRequest(
            reasonCode = ETC,
            detail = "모르는 사람이 계속 보내요"
        )
        private val DRAFT_SAVE_REQUEST = NoteDraftSaveRequest(
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337",
            recipientUserSeq = 2L,
            content = "늘 도와줘서",
            signature = "지민",
            fileIds = listOf(FILE_ID)
        )
        private val SEND_REQUEST = NoteSendRequest(
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337",
            recipientUserSeq = 2L,
            content = "늘 도와줘서 고마워",
            signature = "지민",
            fileIds = listOf(FILE_ID)
        )
        private const val REMOVE_PATH = "/api/notes/received"
        private const val SENT_REMOVE_PATH = "/api/notes/sent"
        private val NOTE_SEQS_REQUEST = NoteSeqsRequest(noteSeqs = listOf(10L, 11L))
        private const val RESTORE_PATH = "/api/notes/trash/restore"
        private const val DELETE_PATH = "/api/notes/trash"
        private const val EMPTY_TRASH_PATH = "/api/notes/trash/all"
    }

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteFacade: NoteFacade

    @Test
    @DisplayName(value = "쪽지 발송에 성공하면 201 응답을 받는다.")
    fun noteSendCreatedDocumentationTest() {
        every {
            noteFacade.sendNote(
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
            noteFacade.sendNote(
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

    @Test
    @DisplayName(value = "업로드가 완료되지 않은 사진을 첨부해 쪽지를 보내면 409 응답을 받는다.")
    fun notUploadedPhotoNoteSendConflictDocumentationTest() {
        every {
            noteFacade.sendNote(
                tlUser = any(),
                command = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_NOT_UPLOADED)

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(SEND_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createNoteSendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "쪽지 발송 한도를 초과하면 429를 응답받는다.")
    fun noteSendLimitDocumentationTest() {
        every {
            noteFacade.sendNote(
                tlUser = any(),
                command = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_SEND_LIMIT_EXCEEDED)

        mockMvc.perform(
            post(SEND_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(SEND_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createNoteSendHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "쪽지 사진 업로드 주소 발급에 성공하면 201 응답을 받는다.")
    fun notePhotoUploadCreatedDocumentationTest() {
        every {
            noteFacade.issueNotePhotoUploads(
                tlUser = any(),
                commands = any(),
                issuedAt = any()
            )
        } returns PHOTO_UPLOADS

        mockMvc.perform(
            post(PHOTO_UPLOAD_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PHOTO_UPLOADS_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createNotePhotoUploadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "사진 업로드 주소 발급 한도를 넘으면 429 응답을 받는다.")
    fun notePhotoUploadLimitDocumentationTest() {
        every {
            noteFacade.issueNotePhotoUploads(
                tlUser = any(),
                commands = any(),
                issuedAt = any()
            )
        } throws ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_LIMIT_EXCEEDED)

        mockMvc.perform(
            post(PHOTO_UPLOAD_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(PHOTO_UPLOADS_REQUEST))
        )
            .andExpect(status().isTooManyRequests)
            .andDo(createNotePhotoUploadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 쪽지 읽음 처리에 성공하면 204 응답을 받는다.")
    fun receivedNoteReadNoContentDocumentationTest() {
        justRun {
            noteCommandService.readReceivedNote(
                tlUser = any(),
                noteSeq = any(),
                readAt = any()
            )
        }

        mockMvc.perform(post(READ_PATH, NOTE_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createReceivedNoteReadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 사람이 아닌 사용자가 쪽지를 읽음 처리하면 404 응답을 받는다.")
    fun notRecipientNoteReadNotFoundDocumentationTest() {
        every {
            noteCommandService.readReceivedNote(
                tlUser = any(),
                noteSeq = any(),
                readAt = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(post(READ_PATH, NOTE_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createReceivedNoteReadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 쪽지 안 읽음 처리에 성공하면 204 응답을 받는다.")
    fun receivedNoteUnreadNoContentDocumentationTest() {
        justRun {
            noteCommandService.unreadReceivedNote(
                tlUser = any(),
                noteSeq = any(),
                unreadAt = any()
            )
        }

        mockMvc.perform(post(UNREAD_PATH, NOTE_SEQ))
            .andExpect(status().isNoContent)
            .andDo(createReceivedNoteUnreadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 사람이 아닌 사용자가 쪽지를 안 읽음 처리하면 404 응답을 받는다.")
    fun notRecipientNoteUnreadNotFoundDocumentationTest() {
        every {
            noteCommandService.unreadReceivedNote(
                tlUser = any(),
                noteSeq = any(),
                unreadAt = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(post(UNREAD_PATH, NOTE_SEQ))
            .andExpect(status().isNotFound)
            .andDo(createReceivedNoteUnreadHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 쪽지를 삭제하면 204 응답을 받는다.")
    fun receivedNoteRemoveNoContentDocumentationTest() {
        justRun {
            noteCommandService.removeReceivedNotes(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            delete(REMOVE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTE_SEQS_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createReceivedNoteRemoveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "보낸 쪽지를 삭제하면 204 응답을 받는다.")
    fun sentNoteRemoveNoContentDocumentationTest() {
        justRun {
            noteCommandService.removeSentNotes(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            delete(SENT_REMOVE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTE_SEQS_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createSentNoteRemoveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내가 받지 않은 쪽지를 삭제하면 404 응답을 받는다.")
    fun notReceivedNoteRemoveNotFoundDocumentationTest() {
        every {
            noteCommandService.removeReceivedNotes(
                tlUser = any(),
                command = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(
            delete(REMOVE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTE_SEQS_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createReceivedNoteRemoveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "휴지통 쪽지를 복원하면 204 응답을 받는다.")
    fun noteRestoreNoContentDocumentationTest() {
        justRun {
            noteCommandService.restoreTrashNotes(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            post(RESTORE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTE_SEQS_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createNoteRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내가 받지 않은 쪽지를 복원하면 404 응답을 받는다.")
    fun notReceivedNoteRestoreNotFoundDocumentationTest() {
        every {
            noteCommandService.restoreTrashNotes(
                tlUser = any(),
                command = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(
            post(RESTORE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTE_SEQS_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createNoteRestoreHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "휴지통 쪽지를 영구 삭제하면 204 응답을 받는다.")
    fun notePermanentDeleteNoContentDocumentationTest() {
        justRun {
            noteCommandService.deleteTrashNotes(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            delete(DELETE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTE_SEQS_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createNotePermanentDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "휴지통에 없는 쪽지를 영구 삭제하면 404 응답을 받는다.")
    fun notTrashedNotePermanentDeleteNotFoundDocumentationTest() {
        every {
            noteCommandService.deleteTrashNotes(
                tlUser = any(),
                command = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(
            delete(DELETE_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(NOTE_SEQS_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createNotePermanentDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "휴지통을 비우면 204 응답을 받는다.")
    fun emptyTrashNoContentDocumentationTest() {
        justRun {
            noteCommandService.emptyTrash(
                tlUser = any(),
                deletedAt = any()
            )
        }

        mockMvc.perform(delete(EMPTY_TRASH_PATH))
            .andExpect(status().isNoContent)
            .andDo(createEmptyTrashHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "임시 저장 쪽지를 삭제하면 204 응답을 받는다.")
    fun noteDraftDeleteNoContentDocumentationTest() {
        justRun {
            noteCommandService.deleteNoteDraft(
                tlUser = any(),
                draftId = any()
            )
        }

        mockMvc.perform(delete(DRAFT_DELETE_PATH, DRAFT_SAVE_REQUEST.draftId))
            .andExpect(status().isNoContent)
            .andDo(createNoteDraftDeleteHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "쪽지를 임시 저장하면 204 응답을 받는다.")
    fun noteDraftSaveNoContentDocumentationTest() {
        justRun {
            noteFacade.saveNoteDraft(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            put(DRAFT_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(DRAFT_SAVE_REQUEST))
        )
            .andExpect(status().isNoContent)
            .andDo(createNoteDraftSaveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "임시 저장이 20개인데 새 쪽지를 임시 저장하면 409 응답을 받는다.")
    fun noteDraftSaveLimitExceededConflictDocumentationTest() {
        every {
            noteFacade.saveNoteDraft(
                tlUser = any(),
                command = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_DRAFT_LIMIT_EXCEEDED)

        mockMvc.perform(
            put(DRAFT_PATH)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(DRAFT_SAVE_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createNoteDraftSaveHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "받은 쪽지를 신고하면 201 응답을 받는다.")
    fun noteReportCreatedDocumentationTest() {
        justRun {
            noteCommandService.reportReceivedNote(
                tlUser = any(),
                command = any()
            )
        }

        mockMvc.perform(
            post(REPORT_PATH, NOTE_SEQ)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REPORT_REQUEST))
        )
            .andExpect(status().isCreated)
            .andDo(createNoteReportHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "내가 받지 않은 쪽지를 신고하면 404 응답을 받는다.")
    fun notReceivedNoteReportNotFoundDocumentationTest() {
        every {
            noteCommandService.reportReceivedNote(
                tlUser = any(),
                command = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)

        mockMvc.perform(
            post(REPORT_PATH, NOTE_SEQ)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REPORT_REQUEST))
        )
            .andExpect(status().isNotFound)
            .andDo(createNoteReportHandler(identifier = IDENTIFIER))
    }

    @Test
    @DisplayName(value = "이미 신고한 쪽지를 다시 신고하면 409 응답을 받는다.")
    fun reportedNoteReportConflictDocumentationTest() {
        every {
            noteCommandService.reportReceivedNote(
                tlUser = any(),
                command = any()
            )
        } throws NoteTypeException.from(codeAndMessage = NOTE_ALREADY_REPORTED)

        mockMvc.perform(
            post(REPORT_PATH, NOTE_SEQ)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(REPORT_REQUEST))
        )
            .andExpect(status().isConflict)
            .andDo(createNoteReportHandler(identifier = IDENTIFIER))
    }
}
