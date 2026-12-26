package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_LIMIT_EXCEEDED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadDto
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_SENT
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_SEND_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NotePhotoPolicy.MAX_COUNT
import com.thanksletter.domain.note.NotePhotoPolicy.UPLOAD_LIMIT
import com.thanksletter.domain.note.NotePhotoPolicy.UPLOAD_URL_EXPIRATION
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.image.repository.ImageQueryRepository
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 쪽지 사진 업로드, 첨부, 열람 통합 테스트")
internal class NoteFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val NOTE_LIMIT_PER_MINUTE = 10
        private const val LIMIT_PERIOD_SECONDS = 60L
        private const val RECENT_SECONDS = 30L
        private const val EXPIRED_SECONDS = 65L
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val CONTENT_TYPE = "image/png"
        private const val OK_STATUS_CODE = 200
        private const val LATCH_TIMEOUT_SECONDS = 10L
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val ISSUED_AT: Instant = Instant.parse("2026-12-06T12:00:00Z")
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var noteFacade: NoteFacade

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var imageQueryRepository: ImageQueryRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var stringRedisTemplate: StringRedisTemplate

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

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
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
    }

    @Test
    @DisplayName(value = "사진 두 장의 업로드 주소를 발급하면 발급 기록을 저장하고 5분 뒤 만료 시각을 응답한다.")
    fun notePhotoUploadIssueTest() {
        val uploads = issueUploads(
            userSeq = SENDER_USER_SEQ,
            count = 2
        )

        val signedHeaders = URI.create(uploads[0].uploadUrl).query
            .substringAfter("X-Amz-SignedHeaders=")
            .substringBefore("&")
            .split(";")
        val savedUploads = imageQueryService.findUploadsToValidate(
            userSeq = SENDER_USER_SEQ,
            fileIds = uploads.map { it.fileId },
            reuseDraftPhotos = false
        )
        val savedUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = Instant.now().plus(Duration.ofDays(1)),
            size = 10
        )

        assertAll(
            { assertEquals(2, savedUploadSeqs.size) },
            { assertEquals(uploads.map { it.fileId }.toSet(), savedUploads.map { it.fileId }.toSet()) },
            { assertEquals(listOf(PHOTO_BYTES.size.toLong(), PHOTO_BYTES.size.toLong()), savedUploads.map { it.fileSize }) },
            { assertEquals("notes/${uploads[0].fileId}.png", uploads[0].objectKey) },
            { assertEquals(ISSUED_AT.plus(UPLOAD_URL_EXPIRATION), uploads[0].expiresAt) },
            { assertTrue("if-none-match" in signedHeaders) }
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

        val command = createSendCommand(fileIds = fileIds)
        val noteSeq = noteFacade.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val detail = noteFacade.findReceivedNoteDetail(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            now = ISSUED_AT
        )

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = noteSeq
        )

        assertAll(
            { assertEquals(fileIds, images.map { it.fileId }) },
            { assertEquals(fileIds, detail.photos.map { it.fileId }) },
            { assertArrayEquals(PHOTO_BYTES, getPhoto(url = detail.photos[0].url)) }
        )
    }

    @Test
    @DisplayName(value = "업로드를 마친 사진 두 장을 첨부해 보내면 보낸 사람은 보낸 쪽지 상세 조회할 때 보낸 순서대로 사진 보기 주소를 받는다.")
    fun notePhotoSentDetailTest() {
        val uploads = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 2
        )
        val fileIds = listOf(uploads[1].fileId, uploads[0].fileId)

        val command = createSendCommand(fileIds = fileIds)
        val noteSeq = noteFacade.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val detail = noteFacade.findSentNoteDetail(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = ISSUED_AT
        )

        assertAll(
            { assertEquals(noteSeq, detail.note.noteSeq) },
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

        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage) },
            { assertTrue(notes.isEmpty()) }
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

        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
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

        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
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
        val command = createSendCommand(fileIds = listOf(upload.fileId))
        noteFacade.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<ImageTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertEquals(1, notes.size) }
        )
    }

    @Test
    @DisplayName(value = "사진을 첨부해 임시 저장하면 임시 저장 사진으로 저장하고 조회할 때 사진 보기 주소를 받는다.")
    fun notePhotoDraftSaveTest() {
        val upload = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]

        val command = createDraftSaveCommand(fileIds = listOf(upload.fileId))
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val draft = noteFacade.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = ISSUED_AT
        )

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = draft.draft.noteDraftSeq
        )

        assertAll(
            { assertEquals(listOf(upload.fileId), images.map { it.fileId }) },
            { assertEquals(listOf(upload.fileId), draft.photos.map { it.fileId }) },
            { assertArrayEquals(PHOTO_BYTES, getPhoto(url = draft.photos[0].url)) }
        )
    }

    @Test
    @DisplayName(value = "사진을 바꿔 다시 임시 저장하면 이전 사진은 임시 저장에서 빠지고 새 사진만 남는다.")
    fun notePhotoDraftReplaceTest() {
        val uploads = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 2
        )
        val firstDraftSaveCommand = createDraftSaveCommand(fileIds = listOf(uploads[0].fileId))
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = firstDraftSaveCommand
        )

        val secondDraftSaveCommand = createDraftSaveCommand(fileIds = listOf(uploads[1].fileId))
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = secondDraftSaveCommand
        )
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = ISSUED_AT
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = draft.noteDraftSeq
        )

        assertEquals(listOf(uploads[1].fileId), images.map { it.fileId })
    }

    @Test
    @DisplayName(value = "임시 저장한 사진을 첨부해 보내면 쪽지 사진으로 옮기고 임시 저장과 임시 저장 사진을 삭제한다.")
    fun draftPhotoNoteSendTest() {
        val upload = issueAndPutUploads(
            userSeq = SENDER_USER_SEQ,
            count = 1
        )[0]
        val draftSaveCommand = createDraftSaveCommand(fileIds = listOf(upload.fileId))
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = ISSUED_AT
        )

        val sendCommand = createSendCommand(fileIds = listOf(upload.fileId))
        val noteSeq = noteFacade.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = sendCommand.copy(draftId = DRAFT_ID)
        )

        val noteImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = noteSeq
        )
        val draftImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = draft.noteDraftSeq
        )
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = ISSUED_AT
        )

        assertAll(
            { assertEquals(listOf(upload.fileId), noteImages.map { it.fileId }) },
            { assertTrue(draftImages.isEmpty()) },
            { assertTrue(drafts.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "이미 업로드한 사진을 같은 주소로 덮어쓸 수 없다.")
    fun uploadOverwriteRejectionTest() {
        val upload = issueAndPutUploads(userSeq = SENDER_USER_SEQ, count = 1).single()

        val status = putPhoto(uploadUrl = upload.uploadUrl, bytes = ByteArray(PHOTO_BYTES.size))

        assertEquals(412, status)
    }

    @Test
    @DisplayName(value = "삭제 예정인 업로드는 사전 조회와 첨부 시점 모두 거절한다.")
    fun pendingDeletionRejectionTest() {
        val upload = issueAndPutUploads(userSeq = SENDER_USER_SEQ, count = 1).single()
        val sender = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val uploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = Instant.now().plus(Duration.ofDays(1)),
            size = 10
        )
        imageCommandService.claimUnattachedImageUploads(imageUploadSeqs = uploadSeqs)

        val validationFailure = assertThrows<ImageTypeException> {
            noteFacade.sendNote(tlUser = sender, command = command)
        }
        val attachmentFailure = assertThrows<ImageTypeException> {
            noteCommandService.sendNote(tlUser = sender, command = command)
        }
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = sender,
            cursor = cursor
        )

        assertEquals(IMAGE_UPLOAD_NOT_FOUND, validationFailure.codeAndMessage)
        assertEquals(IMAGE_UPLOAD_NOT_FOUND, attachmentFailure.codeAndMessage)
        assertTrue(notes.isEmpty())
        assertFalse(imageQueryRepository.existsByFileIds(fileIds = listOf(upload.fileId)))
    }

    @Test
    @DisplayName(value = "발급 한도에 남은 한 장을 동시에 요청하면 한 번만 발급하고 다른 사용자에게는 영향을 주지 않는다.")
    fun concurrentUploadLimitTest() {
        (1 until UPLOAD_LIMIT).chunked(MAX_COUNT).forEach {
            issueUploads(userSeq = SENDER_USER_SEQ, count = it.size)
        }
        val rejected = assertThrows<ImageTypeException> {
            issueUploads(userSeq = SENDER_USER_SEQ, count = 2)
        }
        assertEquals(IMAGE_UPLOAD_LIMIT_EXCEEDED, rejected.codeAndMessage)
        val tasks = List(2) {
            { issueUploads(userSeq = SENDER_USER_SEQ, count = 1) }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)
        val uploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = Instant.now().plus(Duration.ofDays(1)),
            size = UPLOAD_LIMIT + 1
        )

        val failure = results.single { it.isFailure }.exceptionOrNull()
        assertEquals(IMAGE_UPLOAD_LIMIT_EXCEEDED, (failure as ImageTypeException).codeAndMessage)
        assertEquals(UPLOAD_LIMIT, uploadSeqs.size)
        assertEquals(1, issueUploads(userSeq = OTHER_USER_SEQ, count = 1).size)
    }

    @Test
    @DisplayName(value = "같은 사진을 두 트랜잭션이 동시에 첨부하면 먼저 저장한 한 건만 남고 나머지는 409로 거절한다.")
    fun concurrentPhotoAttachmentTest() {
        val upload = issueAndPutUploads(userSeq = SENDER_USER_SEQ, count = 1).single()
        val barrier = CyclicBarrier(2)
        val sender = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val tasks = List(2) {
            {
                transactionTemplate.execute {
                    // 양쪽 모두 첨부 전 스냅샷을 읽은 뒤 경쟁시킨다.
                    assertTrue(noteQueryService.findSentNoteSummariesByCursor(tlUser = sender, cursor = cursor).isEmpty())
                    barrier.await(5, SECONDS)
                    noteCommandService.sendNote(
                        tlUser = sender,
                        command = command
                    )
                }
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)
        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = sender,
            cursor = cursor
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = notes.single().noteSeq
        )

        val failure = results.single { it.isFailure }.exceptionOrNull()
        assertEquals(IMAGE_ALREADY_USED, (failure as ImageTypeException).codeAndMessage)
        assertEquals(listOf(upload.fileId), images.map { it.fileId })
    }

    @Test
    @DisplayName(value = "임시 저장은 새 사진만 확인하고 발송은 기존 사진도 다시 확인한다.")
    fun draftPhotoValidationTest() {
        val saved = issueAndPutUploads(userSeq = SENDER_USER_SEQ, count = 1).single()
        val firstDraftSaveCommand = createDraftSaveCommand(fileIds = listOf(saved.fileId))
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = firstDraftSaveCommand
        )
        val pending = issueUploads(userSeq = SENDER_USER_SEQ, count = 1).single()
        val fileIds = listOf(saved.fileId, pending.fileId)

        val draftUploads = imageQueryService.findUploadsToValidate(
            userSeq = SENDER_USER_SEQ,
            fileIds = fileIds,
            reuseDraftPhotos = true
        )
        val sendUploads = imageQueryService.findUploadsToValidate(
            userSeq = SENDER_USER_SEQ,
            fileIds = fileIds,
            reuseDraftPhotos = false
        )
        val secondDraftSaveCommand = createDraftSaveCommand(fileIds = fileIds)
        val failure = assertThrows<ImageTypeException> {
            noteFacade.saveNoteDraft(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = secondDraftSaveCommand
            )
        }
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = ISSUED_AT
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = draft.noteDraftSeq
        )

        assertEquals(listOf(pending.fileId), draftUploads.map { it.fileId })
        assertEquals(fileIds.toSet(), sendUploads.map { it.fileId }.toSet())
        assertEquals(IMAGE_NOT_UPLOADED, failure.codeAndMessage)
        assertEquals(listOf(saved.fileId), images.map { it.fileId })
    }

    @Test
    @DisplayName(value = "쪽지 발송 한도에 1건이 남은 상태에서 두 건을 동시에 발송하면 한 건만 저장하고 다른 사용자는 발송할 수 있다.")
    fun concurrentNoteSendLimitTest() {
        val sender = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val recipient = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList())
        val replyCommand = command.copy(recipientUserSeq = SENDER_USER_SEQ)
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        repeat(NOTE_LIMIT_PER_MINUTE - 1) {
            noteFacade.sendNote(
                tlUser = sender,
                command = command
            )
        }
        val tasks = List(2) {
            {
                noteFacade.sendNote(
                    tlUser = sender,
                    command = command
                )
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)
        noteFacade.sendNote(
            tlUser = recipient,
            command = replyCommand
        )

        val failure = results.single { it.isFailure }.exceptionOrNull()
        val remainingSeconds = stringRedisTemplate.getExpire("request-quota:note-send:$SENDER_USER_SEQ")
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = sender,
            cursor = cursor
        )
        val replies = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = recipient,
            cursor = cursor
        )
        assertAll(
            { assertEquals(NOTE_SEND_LIMIT_EXCEEDED, (failure as NoteTypeException).codeAndMessage) },
            { assertEquals(NOTE_LIMIT_PER_MINUTE, sentNotes.size) },
            { assertEquals(1, replies.size) },
            { assertTrue(remainingSeconds in 1..LIMIT_PERIOD_SECONDS) }
        )
    }

    @Test
    @DisplayName(value = "한도까지 발송한 쪽지 중 1건만 1분이 지나면 1건만 더 발송할 수 있다.")
    fun slidingNoteSendLimitTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList())
        val now = Instant.now()
        val quotaKey = "request-quota:note-send:$SENDER_USER_SEQ"
        stringRedisTemplate.opsForZSet().add(
            quotaKey,
            "expired",
            now.minusSeconds(EXPIRED_SECONDS).toEpochMilli().toDouble()
        )
        repeat(NOTE_LIMIT_PER_MINUTE - 1) {
            stringRedisTemplate.opsForZSet().add(
                quotaKey,
                "recent-$it",
                now.minusSeconds(RECENT_SECONDS).toEpochMilli().toDouble()
            )
        }

        noteFacade.sendNote(
            tlUser = user,
            command = command
        )
        val exception = assertThrows<NoteTypeException> {
            noteFacade.sendNote(
                tlUser = user,
                command = command
            )
        }

        assertEquals(NOTE_SEND_LIMIT_EXCEEDED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "횟수 제한과 락에서 Redis 오류가 발생해도 한도와 관계없이 쪽지를 발송한다.")
    fun redisFailureNoteSendTest() {
        makeRedisStateUnavailable()
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList())

        val noteSeqs = List(size = NOTE_LIMIT_PER_MINUTE + 1) {
            noteFacade.sendNote(
                tlUser = user,
                command = command
            )
        }

        assertAll(
            { assertEquals(noteSeqs.size, noteSeqs.distinct().size) },
            { assertEquals(noteSeqs.size, countNotes()) }
        )
    }

    @Test
    @DisplayName(value = "Redis 오류가 발생한 동안 같은 임시 저장 쪽지를 동시에 발송하면 1건만 저장한다.")
    fun redisFailureConcurrentDraftSendTest() {
        makeRedisStateUnavailable()
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        val tasks = List(size = 5) {
            {
                noteFacade.sendNote(
                    tlUser = user,
                    command = command
                )
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)

        val rejectedCount = results.count {
            val exception = it.exceptionOrNull()
            exception is LockTypeException
                    || (exception as? NoteTypeException)?.codeAndMessage == NOTE_ALREADY_SENT
        }
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertEquals(results.size - 1, rejectedCount) },
            { assertEquals(1, countNotes()) }
        )
    }

    @Test
    @DisplayName(value = "Redis 오류가 발생한 동안 같은 사용자의 다른 요청이 처리 중이면 LockTypeException이 발생한다.")
    fun redisFailureUserRowLockContentionTest() {
        makeRedisStateUnavailable()
        val command = createSendCommand(fileIds = emptyList())
        val locked = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val holder = Thread {
            transactionTemplate.executeWithoutResult {
                jdbcTemplate.queryForList("SELECT seq FROM user WHERE seq = ? FOR UPDATE", SENDER_USER_SEQ)
                locked.countDown()
                finished.await(
                    LATCH_TIMEOUT_SECONDS,
                    SECONDS
                )
            }
        }
        holder.start()
        locked.await(
            LATCH_TIMEOUT_SECONDS,
            SECONDS
        )

        assertThrows<LockTypeException> {
            noteFacade.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }

        finished.countDown()
        holder.join()
        assertEquals(0, countNotes())
    }

    private fun makeRedisStateUnavailable() {
        listOf("request-quota:note-send:$SENDER_USER_SEQ", "lock:user:$SENDER_USER_SEQ").forEach {
            stringRedisTemplate.opsForValue().set(it, "unavailable")
        }
    }

    private fun countNotes(): Int {
        return jdbcTemplate.queryForList("SELECT seq FROM note").size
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
