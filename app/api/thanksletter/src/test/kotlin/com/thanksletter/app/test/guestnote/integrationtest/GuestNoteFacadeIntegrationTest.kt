package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.note.application.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.NotePhotoUploadDto
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Instant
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
        private const val CONTENT_TYPE = "image/png"
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var noteFacade: NoteFacade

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
