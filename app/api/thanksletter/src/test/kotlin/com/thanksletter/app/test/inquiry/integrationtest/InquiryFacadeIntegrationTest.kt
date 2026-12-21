package com.thanksletter.app.test.inquiry.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.inquiry.application.command.InquiryPhotoUploadCommand
import com.thanksletter.app.core.inquiry.application.command.InquiryRegisterCommand
import com.thanksletter.app.core.inquiry.application.dto.InquiryPhotoUploadDto
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_NOT_FOUND
import com.thanksletter.app.core.inquiry.exception.InquiryTypeException
import com.thanksletter.app.core.inquiry.facade.InquiryFacade
import com.thanksletter.domain.image.ImageType.INQUIRY
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.MAX_COUNT
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.UPLOAD_URL_EXPIRATION
import com.thanksletter.domain.inquiry.InquiryType.BUG
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Instant
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 문의 사진 업로드, 등록, 상세 조회 통합 테스트")
internal class InquiryFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val UNKNOWN_FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private const val CONTENT_TYPE = "image/png"
        private const val TITLE = "사진이 올라가지 않아요"
        private const val CONTENT = "쪽지에 사진을 첨부하면 계속 실패한다고 나옵니다."
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val ISSUED_AT: Instant = Instant.parse("2026-12-21T12:00:00Z")
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var inquiryFacade: InquiryFacade

    @Test
    @DisplayName(value = "사진 두 장의 업로드 주소를 발급하면 발급 기록을 저장하고 문의 사진 경로와 5분 뒤 만료 시각을 응답한다.")
    fun inquiryPhotoUploadIssueTest() {
        val uploads = issueUploads(
            userSeq = USER_SEQ,
            count = 2
        )

        val signedHeaders = URI.create(uploads[0].uploadUrl).query
            .substringAfter("X-Amz-SignedHeaders=")
            .substringBefore("&")
            .split(";")
        val uploadRows = findImageUploadRows()
        assertAll(
            { assertEquals(uploads.map { it.fileId }, uploadRows.map { it["file_id"] }) },
            { assertEquals(listOf(USER_SEQ, USER_SEQ), uploadRows.map { it["user_seq"] }) },
            { assertEquals("inquiries/${uploads[0].fileId}.png", uploads[0].objectKey) },
            { assertEquals(ISSUED_AT.plus(UPLOAD_URL_EXPIRATION), uploads[0].expiresAt) },
            { assertTrue("if-none-match" in signedHeaders) }
        )
    }

    @Test
    @DisplayName(value = "사진 없이 문의를 등록하면 문의를 저장하고 문의 식별자를 반환한다.")
    fun inquiryRegisterWithoutPhotoTest() {
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = createRegisterCommand(fileIds = emptyList())
        )

        val rows = findInquiryRows()
        assertAll(
            { assertEquals(1, rows.size) },
            { assertEquals(inquirySeq, rows[0]["seq"]) },
            { assertEquals(USER_SEQ, rows[0]["user_seq"]) },
            { assertEquals(BUG.name, rows[0]["inquiry_type"]) },
            { assertEquals(TITLE, rows[0]["title"]) },
            { assertEquals(CONTENT, rows[0]["content"]) },
            { assertTrue(findImageRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "업로드를 마친 사진 5장을 첨부해 문의를 등록하면 보낸 순서대로 문의 사진으로 저장한다.")
    fun inquiryRegisterWithMaxPhotosTest() {
        val uploads = issueAndPutUploads(
            userSeq = USER_SEQ,
            count = MAX_COUNT
        )
        val fileIds = uploads.map { it.fileId }.reversed()

        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = createRegisterCommand(fileIds = fileIds)
        )

        val imageRows = findImageRows()
        assertAll(
            { assertEquals(fileIds, imageRows.map { it["file_id"] }) },
            { assertEquals(List(MAX_COUNT) { INQUIRY.name }, imageRows.map { it["image_type"] }) },
            { assertEquals(List(MAX_COUNT) { inquirySeq }, imageRows.map { it["target_seq"] }) },
            { assertEquals((1..MAX_COUNT).toList(), imageRows.map { it["sort_order"] }) },
            { assertEquals(List(MAX_COUNT) { true }, findImageUploadRows().map { it["attached"] }) }
        )
    }

    @Test
    @DisplayName(value = "업로드 주소만 발급받고 올리지 않은 사진을 첨부하면 IMAGE_NOT_UPLOADED 예외가 발생하고 문의를 저장하지 않는다.")
    fun notUploadedPhotoInquiryRegisterRejectionTest() {
        val upload = issueUploads(
            userSeq = USER_SEQ,
            count = 1
        )[0]

        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = createRegisterCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertAll(
            { assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage) },
            { assertTrue(findInquiryRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 발급받은 사진을 첨부하면 IMAGE_UPLOAD_NOT_FOUND 예외가 발생하고 문의를 저장하지 않는다.")
    fun otherUserPhotoInquiryRegisterRejectionTest() {
        val upload = issueAndPutUploads(
            userSeq = OTHER_USER_SEQ,
            count = 1
        )[0]

        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = createRegisterCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertAll(
            { assertEquals(IMAGE_UPLOAD_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(findInquiryRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "발급 기록이 없는 사진 fileId를 첨부하면 IMAGE_UPLOAD_NOT_FOUND 예외가 발생한다.")
    fun unknownPhotoInquiryRegisterRejectionTest() {
        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = createRegisterCommand(fileIds = listOf(UNKNOWN_FILE_ID))
            )
        }

        assertEquals(IMAGE_UPLOAD_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 다른 문의에 첨부한 사진을 다시 첨부하면 IMAGE_ALREADY_USED 예외가 발생한다.")
    fun usedPhotoInquiryRegisterRejectionTest() {
        val upload = issueAndPutUploads(
            userSeq = USER_SEQ,
            count = 1
        )[0]
        inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = createRegisterCommand(fileIds = listOf(upload.fileId))
        )

        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = createRegisterCommand(fileIds = listOf(upload.fileId))
            )
        }

        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertEquals(1, findInquiryRows().size) }
        )
    }

    @Test
    @DisplayName(value = "사진을 첨부한 내 문의를 상세 조회하면 보낸 순서대로 사진 보기 주소를 받고 답변 전에는 답변이 없다.")
    fun inquiryDetailWithPhotosTest() {
        val uploads = issueAndPutUploads(
            userSeq = USER_SEQ,
            count = 2
        )
        val fileIds = listOf(uploads[1].fileId, uploads[0].fileId)
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = createRegisterCommand(fileIds = fileIds)
        )

        val result = inquiryFacade.findInquiryDetail(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            inquirySeq = inquirySeq
        )

        assertAll(
            { assertEquals(inquirySeq, result.inquiry.seq) },
            { assertEquals(BUG, result.inquiry.inquiryType) },
            { assertEquals(TITLE, result.inquiry.title) },
            { assertEquals(CONTENT, result.inquiry.content) },
            { assertEquals(fileIds, result.photos.map { it.fileId }) },
            { assertArrayEquals(PHOTO_BYTES, getPhoto(url = result.photos[0].url)) },
            { assertNull(result.inquiry.answerContent) },
            { assertNull(result.inquiry.answeredAt) }
        )
    }

    @Test
    @DisplayName(value = "답변한 내 문의를 상세 조회하면 답변 내용과 답변 시각을 받는다.")
    fun answeredInquiryDetailTest() {
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = createRegisterCommand(fileIds = emptyList())
        )
        val answeredAt = LocalDateTime.of(2026, 12, 21, 5, 30)
        updateInquiryAnswer(
            inquirySeq = inquirySeq,
            answerContent = "문제를 수정했습니다.",
            answeredAt = answeredAt
        )

        val result = inquiryFacade.findInquiryDetail(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            inquirySeq = inquirySeq
        )

        assertAll(
            { assertEquals("문제를 수정했습니다.", result.inquiry.answerContent) },
            { assertEquals(answeredAt, result.inquiry.answeredAt) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 문의를 상세 조회하면 INQUIRY_NOT_FOUND 예외가 발생한다.")
    fun otherUserInquiryDetailRejectionTest() {
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = createRegisterCommand(fileIds = emptyList())
        )

        val exception = assertThrows<InquiryTypeException> {
            inquiryFacade.findInquiryDetail(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                inquirySeq = inquirySeq
            )
        }

        assertEquals(INQUIRY_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "없는 문의를 상세 조회하면 INQUIRY_NOT_FOUND 예외가 발생한다.")
    fun unknownInquiryDetailRejectionTest() {
        val exception = assertThrows<InquiryTypeException> {
            inquiryFacade.findInquiryDetail(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                inquirySeq = 999L
            )
        }

        assertEquals(INQUIRY_NOT_FOUND, exception.codeAndMessage)
    }

    private fun issueAndPutUploads(
        userSeq: Long,
        count: Int
    ): List<InquiryPhotoUploadDto> {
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
    ): List<InquiryPhotoUploadDto> {
        return inquiryFacade.issueInquiryPhotoUploads(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            commands = (1..count).map {
                InquiryPhotoUploadCommand(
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
            .header("If-None-Match", "*")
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

    private fun createRegisterCommand(fileIds: List<String>): InquiryRegisterCommand {
        return InquiryRegisterCommand(
            type = BUG,
            title = TITLE,
            content = CONTENT,
            fileIds = fileIds
        )
    }
}
