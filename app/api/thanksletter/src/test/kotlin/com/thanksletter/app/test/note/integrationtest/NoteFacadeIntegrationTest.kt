package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.note.application.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.app.core.note.application.dto.NotePhotoUploadDto
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NotePhotoPolicy.UPLOAD_URL_EXPIRATION
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 쪽지 사진 업로드, 첨부, 열람 통합 테스트")
internal class NoteFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val CONTENT_TYPE = "image/png"
        private const val OK_STATUS_CODE = 200
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val ISSUED_AT: Instant = Instant.parse("2026-12-06T12:00:00Z")
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var noteFacade: NoteFacade

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = SENDER_USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = RECIPIENT_USER_SEQ,
            nickname = "민서"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서준"
        )
        insertFriends(
            source = SENDER_USER_SEQ,
            target = RECIPIENT_USER_SEQ,
            deleted = false
        )
    }

    @Test
    @DisplayName(value = "사진 두 장의 업로드 주소를 발급하면 발급 기록을 저장하고 5분 뒤 만료 시각을 응답한다.")
    fun notePhotoUploadIssueTest() {
        val uploads = issueUploads(
            userSeq = SENDER_USER_SEQ,
            count = 2
        )

        val uploadRows = findImageUploadRows()
        assertAll(
            { assertEquals(2, uploadRows.size) },
            { assertEquals(uploads.map { it.fileId }, uploadRows.map { it["file_id"] }) },
            { assertEquals(listOf(SENDER_USER_SEQ, SENDER_USER_SEQ), uploadRows.map { it["user_seq"] }) },
            { assertEquals(listOf(PHOTO_BYTES.size.toLong(), PHOTO_BYTES.size.toLong()), uploadRows.map { it["file_size"] }) },
            { assertEquals("notes/${uploads[0].fileId}.png", uploads[0].objectKey) },
            { assertEquals(ISSUED_AT.plus(UPLOAD_URL_EXPIRATION), uploads[0].expiresAt) }
        )
    }

    @Test
    @DisplayName(value = "발급한 업로드 주소로 같은 형식과 크기의 사진을 올리면 파일 저장소에 저장된다.")
    fun notePhotoUploadUrlPutTest() {
        val upload = issueUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]

        val statusCode = putPhoto(
            uploadUrl = upload.uploadUrl,
            bytes = PHOTO_BYTES
        )

        assertEquals(OK_STATUS_CODE, statusCode)
    }

    @Test
    @DisplayName(value = "업로드를 마친 사진 두 장을 첨부해 보내면 보낸 순서대로 쪽지 사진으로 저장하고 받은 사람은 열람할 때 사진 보기 주소를 받는다.")
    fun notePhotoSendAndReadTest() {
        val uploads = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 2
        )
        val fileIds = listOf(uploads[1].fileId, uploads[0].fileId)

        val noteSeq = noteFacade.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createSendCommand(fileIds = fileIds)
        )
        val detail = noteFacade.findReceivedNoteDetail(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq
        )

        val images = findImageRows()
        assertAll(
            { assertEquals(listOf(NOTE.name, NOTE.name), images.map { it["image_type"] }) },
            { assertEquals(listOf(noteSeq, noteSeq), images.map { it["target_seq"] }) },
            { assertEquals(fileIds, images.map { it["file_id"] }) },
            { assertEquals(fileIds, detail.photos.map { it.fileId }) },
            { assertArrayEquals(PHOTO_BYTES, getPhoto(url = detail.photos[0].url)) }
        )
    }

    @Test
    @DisplayName(value = "업로드 주소만 발급받고 올리지 않은 사진을 첨부해 보내면 IMAGE_NOT_UPLOADED 예외가 발생하고 쪽지를 저장하지 않는다.")
    fun notUploadedPhotoNoteSendRejectionTest() {
        val upload = issueUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]

        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertAll(
            { assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage) },
            { assertTrue(findNoteRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "발급받을 때보다 작은 사진을 올린 뒤 첨부해 보내면 IMAGE_NOT_UPLOADED 예외가 발생한다.")
    fun smallerPhotoNoteSendRejectionTest() {
        val upload = issueUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]
        putPhoto(
            uploadUrl = upload.uploadUrl,
            bytes = PHOTO_BYTES.copyOf(newSize = PHOTO_BYTES.size - 1)
        )

        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "다른 사용자가 발급받은 사진을 첨부해 보내면 IMAGE_UPLOAD_NOT_FOUND 예외가 발생한다.")
    fun otherUserPhotoNoteSendRejectionTest() {
        val upload = issueAndPutUploads(
            userSeq = OTHER_USER_SEQ,
            count = 1
        )[0]

        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertEquals(IMAGE_UPLOAD_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 보낸 쪽지에 첨부한 사진을 다른 쪽지에 다시 첨부하면 IMAGE_ALREADY_USED 예외가 발생한다.")
    fun usedPhotoNoteSendRejectionTest() {
        val upload = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]
        noteFacade.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createSendCommand(fileIds = listOf(upload.fileId))
        )

        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertEquals(1, findNoteRows().size) }
        )
    }

    @Test
    @DisplayName(value = "사진을 첨부해 임시 저장하면 임시 저장 사진으로 저장하고 조회할 때 사진 보기 주소를 받는다.")
    fun notePhotoDraftSaveTest() {
        val upload = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]

        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createDraftSaveCommand(fileIds = listOf(upload.fileId))
        )
        val draft = noteFacade.findNoteDraft(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ), now = ISSUED_AT)

        val images = findImageRows()
        assertAll(
            { assertEquals(listOf(NOTE_DRAFT.name), images.map { it["image_type"] }) },
            { assertEquals(listOf(upload.fileId), draft?.photos?.map { it.fileId }) },
            { assertArrayEquals(PHOTO_BYTES, getPhoto(url = draft!!.photos[0].url)) }
        )
    }

    @Test
    @DisplayName(value = "사진을 바꿔 다시 임시 저장하면 이전 사진은 임시 저장에서 빠지고 새 사진만 남는다.")
    fun notePhotoDraftReplaceTest() {
        val uploads = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 2
        )
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createDraftSaveCommand(fileIds = listOf(uploads[0].fileId))
        )

        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createDraftSaveCommand(fileIds = listOf(uploads[1].fileId))
        )

        assertEquals(listOf(uploads[1].fileId), findImageRows().map { it["file_id"] })
    }

    @Test
    @DisplayName(value = "임시 저장한 사진을 첨부해 보내면 쪽지 사진으로 옮기고 임시 저장과 임시 저장 사진을 삭제한다.")
    fun draftPhotoNoteSendTest() {
        val upload = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createDraftSaveCommand(fileIds = listOf(upload.fileId))
        )

        val noteSeq = noteFacade.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createSendCommand(fileIds = listOf(upload.fileId)).copy(draftId = DRAFT_ID)
        )

        val images = findImageRows()
        assertAll(
            { assertEquals(listOf(NOTE.name), images.map { it["image_type"] }) },
            { assertEquals(listOf(noteSeq), images.map { it["target_seq"] }) },
            { assertTrue(findNoteDraftRows().isEmpty()) }
        )
    }

    private fun issueAndPutUploads(
        userSeq: Long,
        count: Int
    ): List<NotePhotoUploadDto> {
        val uploads = issueUploads(
            userSeq = userSeq,
            count = count
        )
        uploads.forEach {
            putPhoto(
                uploadUrl = it.uploadUrl,
                bytes = PHOTO_BYTES
            )
        }
        return uploads
    }

    private fun issueUploads(
        userSeq: Long,
        count: Int
    ): List<NotePhotoUploadDto> {
        return noteFacade.issueNotePhotoUploads(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            commands = (1..count).map {
                NotePhotoUploadCommand(
                    contentType = CONTENT_TYPE,
                    fileSize = PHOTO_BYTES.size.toLong()
                )
            },
            issuedAt = ISSUED_AT
        )
    }

    private fun putPhoto(
        uploadUrl: String,
        bytes: ByteArray
    ): Int {
        val request = HttpRequest.newBuilder(URI.create(uploadUrl))
            .header("Content-Type", CONTENT_TYPE)
            .PUT(BodyPublishers.ofByteArray(bytes))
            .build()
        return httpClient.send(request, BodyHandlers.discarding()).statusCode()
    }

    private fun getPhoto(url: String): ByteArray {
        val request = HttpRequest.newBuilder(URI.create(url))
            .GET()
            .build()
        return httpClient.send(request, BodyHandlers.ofByteArray()).body()
    }

    private fun createSendCommand(fileIds: List<String>): NoteSendCommand {
        return NoteSendCommand(
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "사진 보내",
            signature = "지민",
            fileIds = fileIds
        )
    }

    private fun createDraftSaveCommand(fileIds: List<String>): NoteDraftSaveCommand {
        return NoteDraftSaveCommand(
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "작성 중",
            signature = null,
            fileIds = fileIds,
            savedAt = ISSUED_AT,
            draftId = DRAFT_ID
        )
    }
}
