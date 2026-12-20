package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.NotePhotoUploadDto
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 비회원 쪽지 사진 첨부 통합 테스트")
internal class GuestNoteFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val CONTENT_TYPE = "image/png"
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var noteFacade: NoteFacade

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = SENDER_USER_SEQ,
            nickname = "지민"
        )
    }

    @Test
    @DisplayName(value = "업로드를 마친 사진 두 장을 첨부해 보내면 보낸 순서대로 비회원 쪽지 사진으로 저장한다.")
    fun guestNotePhotoSendTest() {
        val uploads = issueAndPutUploads(count = 2)
        val fileIds = listOf(uploads[1].fileId, uploads[0].fileId)

        val result = guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createSendCommand(fileIds = fileIds)
        )

        val images = findImageRows()
        assertAll(
            { assertEquals(listOf(GUEST_NOTE.name, GUEST_NOTE.name), images.map { it["image_type"] }) },
            { assertEquals(listOf(result.guestNoteSeq, result.guestNoteSeq), images.map { it["target_seq"] }) },
            { assertEquals(fileIds, images.map { it["file_id"] }) }
        )
    }

    @Test
    @DisplayName(value = "업로드 주소만 발급받고 올리지 않은 사진을 첨부해 보내면 IMAGE_NOT_UPLOADED 예외가 발생하고 비회원 쪽지를 저장하지 않는다.")
    fun notUploadedPhotoGuestNoteSendRejectionTest() {
        val upload = issueUploads(count = 1)[0]

        val exception = assertThrows<ImageTypeException> {
            guestNoteFacade.sendGuestNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertAll(
            { assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage) },
            { assertTrue(findGuestNoteRows().isEmpty()) },
            { assertTrue(findImageRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "임시 저장한 사진을 첨부해 보내면 비회원 쪽지 사진으로 옮기고 임시 저장을 삭제한다.")
    fun draftPhotoGuestNoteSendTest() {
        val uploads = issueAndPutUploads(count = 2)
        saveNoteDraft(fileIds = uploads.map { it.fileId })

        val result = guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createSendCommand(fileIds = listOf(uploads[1].fileId)).copy(draftId = DRAFT_ID)
        )

        val image = findImageRows().single()
        assertAll(
            { assertEquals(GUEST_NOTE.name, image["image_type"]) },
            { assertEquals(result.guestNoteSeq, image["target_seq"]) },
            { assertEquals(uploads[1].fileId, image["file_id"]) },
            { assertEquals(listOf(false, true), findImageUploadRows().map { it["attached"] }) },
            { assertTrue(findNoteDraftRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "임시 저장으로 비회원 쪽지를 보낸 뒤 같은 임시 저장을 다시 삭제해도 비회원 쪽지 사진은 남는다.")
    fun draftDeleteAfterGuestNoteSendTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        saveNoteDraft(fileIds = listOf(upload.fileId))
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = createSendCommand(fileIds = listOf(upload.fileId)).copy(draftId = DRAFT_ID)
        )

        noteCommandService.deleteNoteDraft(
            tlUser = user,
            draftId = DRAFT_ID
        )

        assertAll(
            { assertEquals(listOf(GUEST_NOTE.name), findImageRows().map { it["image_type"] }) },
            { assertEquals(listOf(true), findImageUploadRows().map { it["attached"] }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 임시 저장 식별자로 보내면 그 임시 저장을 유지하고 비회원 쪽지를 저장한다.")
    fun otherUserDraftGuestNoteSendTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서연"
        )
        insertNoteDraft(
            userSeq = OTHER_USER_SEQ,
            recipientUserSeq = null,
            content = "작성 중",
            savedAt = LocalDateTime.ofInstant(SENT_AT, UTC),
            draftId = DRAFT_ID
        )

        guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        )

        assertAll(
            { assertEquals(1, findGuestNoteRows().size) },
            { assertEquals(listOf(OTHER_USER_SEQ), findNoteDraftRows().map { it["user_seq"] }) }
        )
    }

    @Test
    @DisplayName(value = "임시 저장 식별자 없이 임시 저장한 사진을 첨부해 보내면 IMAGE_ALREADY_USED 예외가 발생하고 임시 저장을 유지한다.")
    fun draftPhotoGuestNoteSendWithoutDraftIdTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        saveNoteDraft(fileIds = listOf(upload.fileId))

        val exception = assertThrows<ImageTypeException> {
            guestNoteFacade.sendGuestNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertTrue(findGuestNoteRows().isEmpty()) },
            { assertEquals(1, findNoteDraftRows().size) },
            { assertEquals(listOf(NOTE_DRAFT.name), findImageRows().map { it["image_type"] }) }
        )
    }

    @Test
    @DisplayName(value = "이미 사용한 사진이 섞여 발송에 실패하면 임시 저장과 임시 저장 사진을 유지한다.")
    fun draftRemainsAfterGuestNoteSendFailureTest() {
        val uploads = issueAndPutUploads(count = 2)
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = createSendCommand(fileIds = listOf(uploads[0].fileId))
        )
        saveNoteDraft(fileIds = listOf(uploads[1].fileId))

        val exception = assertThrows<ImageTypeException> {
            guestNoteFacade.sendGuestNote(
                tlUser = user,
                command = createSendCommand(fileIds = uploads.map { it.fileId }).copy(draftId = DRAFT_ID)
            )
        }

        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertEquals(1, findGuestNoteRows().size) },
            { assertEquals(1, findNoteDraftRows().size) },
            { assertEquals(listOf(GUEST_NOTE.name, NOTE_DRAFT.name), findImageRows().map { it["image_type"] }) },
            { assertEquals(listOf(true, true), findImageUploadRows().map { it["attached"] }) }
        )
    }

    @Test
    @DisplayName(value = "사진이 있는 같은 쪽지를 동시에 임시 저장하고 비회원에게 보내면 비회원 쪽지 사진만 남는다.")
    fun concurrentDraftSaveGuestNoteSendTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        saveNoteDraft(fileIds = listOf(upload.fileId))
        val tasks: List<() -> Unit> = listOf(
            { saveNoteDraft(fileIds = listOf(upload.fileId)) },
            {
                guestNoteFacade.sendGuestNote(
                    tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                    command = createSendCommand(fileIds = listOf(upload.fileId)).copy(draftId = DRAFT_ID)
                )
                Unit
            }
        )

        val results = ConcurrencyExecutor.run(tasks = tasks)

        results[0].exceptionOrNull()?.let {
            assertEquals(IMAGE_ALREADY_USED, (it as ImageTypeException).codeAndMessage)
        }
        assertAll(
            { assertTrue(results[1].isSuccess) },
            { assertEquals(1, findGuestNoteRows().size) },
            { assertEquals(listOf(GUEST_NOTE.name), findImageRows().map { it["image_type"] }) },
            { assertTrue(findNoteDraftRows().isEmpty()) }
        )
    }

    private fun saveNoteDraft(fileIds: List<String>) {
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = NoteDraftSaveCommand(
                recipientUserSeq = null,
                content = "작성 중",
                signature = null,
                fileIds = fileIds,
                savedAt = SENT_AT,
                draftId = DRAFT_ID
            )
        )
    }

    private fun issueAndPutUploads(count: Int): List<NotePhotoUploadDto> {
        val uploads = issueUploads(count = count)
        uploads.forEach { putPhoto(uploadUrl = it.uploadUrl) }
        return uploads
    }

    private fun issueUploads(count: Int): List<NotePhotoUploadDto> {
        return noteFacade.issueNotePhotoUploads(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            commands = (1..count).map {
                NotePhotoUploadCommand(
                    contentType = CONTENT_TYPE,
                    fileSize = PHOTO_BYTES.size.toLong()
                )
            },
            issuedAt = SENT_AT
        )
    }

    private fun putPhoto(uploadUrl: String): Int {
        val request = HttpRequest.newBuilder(URI.create(uploadUrl))
            .header("Content-Type", CONTENT_TYPE)
            .header("If-None-Match", "*")
            .PUT(BodyPublishers.ofByteArray(PHOTO_BYTES))
            .build()
        return httpClient.send(request, BodyHandlers.discarding()).statusCode()
    }

    private fun createSendCommand(fileIds: List<String>): GuestNoteSendCommand {
        return GuestNoteSendCommand(
            content = "사진 보내",
            signature = "지민",
            password = "pass1234",
            fileIds = fileIds,
            sentAt = SENT_AT
        )
    }
}
