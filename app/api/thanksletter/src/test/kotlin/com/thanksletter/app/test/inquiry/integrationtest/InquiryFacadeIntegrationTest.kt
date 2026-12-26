package com.thanksletter.app.test.inquiry.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryPhotoUploadCommand
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryPhotoUploadDto
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryRegisterCommand
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_NOT_FOUND
import com.thanksletter.app.core.inquiry.exception.InquiryCodeAndMessage.INQUIRY_REGISTER_LIMIT_EXCEEDED
import com.thanksletter.app.core.inquiry.exception.InquiryTypeException
import com.thanksletter.app.core.inquiry.facade.InquiryFacade
import com.thanksletter.domain.image.ImageType.INQUIRY
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.MAX_COUNT
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.UPLOAD_URL_EXPIRATION
import com.thanksletter.domain.inquiry.InquiryType.BUG
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity
import com.thanksletter.storage.rdb.core.inquiry.repository.InquiryCommandRepository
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
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 문의 사진 업로드, 등록, 상세 조회 통합 테스트")
internal class InquiryFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val INQUIRY_LIMIT_PER_MINUTE = 3
        private const val LIMIT_PERIOD_SECONDS = 60L
        private const val RECENT_SECONDS = 30L
        private const val EXPIRED_SECONDS = 65L
        private const val UNKNOWN_FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private const val CONTENT_TYPE = "image/png"
        private const val TITLE = "사진이 올라가지 않아요"
        private const val CONTENT = "쪽지에 사진을 첨부하면 계속 실패한다고 나옵니다."
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val ISSUED_AT: Instant = Instant.parse("2026-12-21T12:00:00Z")
        private val UNATTACHED_CREATED_BEFORE: Instant = Instant.parse("2100-01-01T00:00:00Z")
        private val FIRST_PAGE = Cursor(
            index = null,
            limit = 20
        )
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var inquiryFacade: InquiryFacade

    @Autowired
    private lateinit var inquiryQueryService: InquiryQueryUseCase

    @Autowired
    private lateinit var inquiryCommandRepository: InquiryCommandRepository

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var imageUploadQueryRepository: ImageUploadQueryRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var stringRedisTemplate: StringRedisTemplate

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
        val savedUploads = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = USER_SEQ,
            fileIds = uploads.map { it.fileId }
        )
        assertAll(
            { assertEquals(uploads.map { it.fileId }, savedUploads.sortedBy { it.seq }.map { it.fileId }) },
            { assertEquals(listOf(USER_SEQ, USER_SEQ), savedUploads.map { it.userSeq }) },
            { assertEquals("inquiries/${uploads[0].fileId}.png", uploads[0].objectKey) },
            { assertEquals(ISSUED_AT.plus(UPLOAD_URL_EXPIRATION), uploads[0].expiresAt) },
            { assertTrue("if-none-match" in signedHeaders) }
        )
    }

    @Test
    @DisplayName(value = "사진 없이 문의를 등록하면 문의를 저장하고 문의 식별자를 반환한다.")
    fun inquiryRegisterWithoutPhotoTest() {
        val command = createRegisterCommand(fileIds = emptyList())
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = FIRST_PAGE
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = INQUIRY,
            targetSeq = inquirySeq
        )
        assertAll(
            { assertEquals(1, inquiries.size) },
            { assertEquals(inquirySeq, inquiries[0].seq) },
            { assertEquals(USER_SEQ, inquiries[0].userSeq) },
            { assertEquals(BUG, inquiries[0].inquiryType) },
            { assertEquals(TITLE, inquiries[0].title) },
            { assertEquals(CONTENT, inquiries[0].content) },
            { assertTrue(images.isEmpty()) }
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

        val command = createRegisterCommand(fileIds = fileIds)
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = INQUIRY,
            targetSeq = inquirySeq
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = MAX_COUNT
        )
        assertAll(
            { assertEquals(fileIds, images.map { it.fileId }) },
            { assertEquals((1..MAX_COUNT).toList(), images.map { it.sortOrder }) },
            { assertTrue(unattachedImageUploadSeqs.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "업로드 주소만 발급받고 올리지 않은 사진을 첨부하면 IMAGE_NOT_UPLOADED 예외가 발생하고 문의를 저장하지 않는다.")
    fun notUploadedPhotoInquiryRegisterRejectionTest() {
        val upload = issueUploads(
            userSeq = USER_SEQ,
            count = 1
        )[0]

        val command = createRegisterCommand(fileIds = listOf(upload.fileId))
        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage) },
            { assertTrue(inquiries.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 발급받은 사진을 첨부하면 IMAGE_UPLOAD_NOT_FOUND 예외가 발생하고 문의를 저장하지 않는다.")
    fun otherUserPhotoInquiryRegisterRejectionTest() {
        val upload = issueAndPutUploads(
            userSeq = OTHER_USER_SEQ,
            count = 1
        )[0]

        val command = createRegisterCommand(fileIds = listOf(upload.fileId))
        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(IMAGE_UPLOAD_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(inquiries.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "발급 기록이 없는 사진 fileId를 첨부하면 IMAGE_UPLOAD_NOT_FOUND 예외가 발생한다.")
    fun unknownPhotoInquiryRegisterRejectionTest() {
        val command = createRegisterCommand(fileIds = listOf(UNKNOWN_FILE_ID))
        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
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
        val command = createRegisterCommand(fileIds = listOf(upload.fileId))
        inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val exception = assertThrows<ImageTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertEquals(1, inquiries.size) }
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
        val command = createRegisterCommand(fileIds = fileIds)
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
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
        val answeredAt = LocalDateTime.of(2026, 12, 21, 5, 30)
        val answeredInquiry = InquiryJpaEntity(
            userSeq = USER_SEQ,
            inquiryType = BUG,
            title = TITLE,
            content = CONTENT,
            _answerContent = "문제를 수정했습니다.",
            _answeredAt = answeredAt
        )
        transactionTemplate.executeWithoutResult { inquiryCommandRepository.save(inquiry = answeredInquiry) }

        val result = inquiryFacade.findInquiryDetail(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            inquirySeq = answeredInquiry.seq!!
        )

        assertAll(
            { assertEquals("문제를 수정했습니다.", result.inquiry.answerContent) },
            { assertEquals(answeredAt, result.inquiry.answeredAt) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 문의를 상세 조회하면 INQUIRY_NOT_FOUND 예외가 발생한다.")
    fun otherUserInquiryDetailRejectionTest() {
        val command = createRegisterCommand(fileIds = emptyList())
        val inquirySeq = inquiryFacade.registerInquiry(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = command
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

    @Test
    @DisplayName(value = "문의 등록 한도에 1건이 남은 상태에서 두 건을 동시에 등록하면 한 건만 저장하고 다른 사용자는 등록할 수 있다.")
    fun concurrentInquiryRegisterLimitTest() {
        val user = createThanksLetterUser(userSeq = USER_SEQ)
        val otherUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ)
        val command = createRegisterCommand(fileIds = emptyList())
        repeat(INQUIRY_LIMIT_PER_MINUTE - 1) {
            inquiryFacade.registerInquiry(
                tlUser = user,
                command = command
            )
        }
        val tasks = List(2) {
            {
                inquiryFacade.registerInquiry(
                    tlUser = user,
                    command = command
                )
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)
        inquiryFacade.registerInquiry(
            tlUser = otherUser,
            command = command
        )

        val failure = results.single { it.isFailure }.exceptionOrNull()
        val remainingSeconds = stringRedisTemplate.getExpire("request-quota:inquiry-register:$USER_SEQ")
        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = user,
            cursor = FIRST_PAGE
        )
        val otherUserInquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = otherUser,
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(INQUIRY_REGISTER_LIMIT_EXCEEDED, (failure as InquiryTypeException).codeAndMessage) },
            { assertEquals(INQUIRY_LIMIT_PER_MINUTE, inquiries.size) },
            { assertEquals(1, otherUserInquiries.size) },
            { assertTrue(remainingSeconds in 1..LIMIT_PERIOD_SECONDS) }
        )
    }

    @Test
    @DisplayName(value = "한도까지 등록한 문의 중 1건만 1분이 지나면 1건만 더 등록할 수 있다.")
    fun slidingInquiryRegisterLimitTest() {
        val user = createThanksLetterUser(userSeq = USER_SEQ)
        val command = createRegisterCommand(fileIds = emptyList())
        val now = Instant.now()
        val quotaKey = "request-quota:inquiry-register:$USER_SEQ"
        stringRedisTemplate.opsForZSet().add(
            quotaKey,
            "expired",
            now.minusSeconds(EXPIRED_SECONDS).toEpochMilli().toDouble()
        )
        repeat(INQUIRY_LIMIT_PER_MINUTE - 1) {
            stringRedisTemplate.opsForZSet().add(
                quotaKey,
                "recent-$it",
                now.minusSeconds(RECENT_SECONDS).toEpochMilli().toDouble()
            )
        }

        inquiryFacade.registerInquiry(
            tlUser = user,
            command = command
        )
        val exception = assertThrows<InquiryTypeException> {
            inquiryFacade.registerInquiry(
                tlUser = user,
                command = command
            )
        }

        assertEquals(INQUIRY_REGISTER_LIMIT_EXCEEDED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "횟수 제한과 락에서 Redis 오류가 발생해도 한도와 관계없이 문의를 등록한다.")
    fun redisFailureInquiryRegisterTest() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
        listOf("request-quota:inquiry-register:$USER_SEQ", "lock:user:$USER_SEQ").forEach {
            stringRedisTemplate.opsForValue().set(it, "unavailable")
        }
        val user = createThanksLetterUser(userSeq = USER_SEQ)
        val command = createRegisterCommand(fileIds = emptyList())

        repeat(INQUIRY_LIMIT_PER_MINUTE + 1) {
            inquiryFacade.registerInquiry(
                tlUser = user,
                command = command
            )
        }

        val inquiries = inquiryQueryService.findInquirySummariesByCursor(
            tlUser = user,
            cursor = FIRST_PAGE
        )
        assertEquals(INQUIRY_LIMIT_PER_MINUTE + 1, inquiries.size)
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
