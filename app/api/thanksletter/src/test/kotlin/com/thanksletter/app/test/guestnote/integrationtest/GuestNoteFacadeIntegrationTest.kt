package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteTransferCommand
import com.thanksletter.app.core.guestnote.application.dto.query.GuestNoteOpenResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.persistence.GuestNoteTransferQueryRepository
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_NOT_UPLOADED
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadDto
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy.LINK_VALID_DURATION
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteCommandRepository
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteQueryRepository
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 비회원 쪽지 사진 첨부 통합 테스트")
internal class GuestNoteFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val DUPLICATED_LINK_TOKEN = "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz"
        private const val CONTENT_TYPE = "image/png"
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val UNATTACHED_CREATED_BEFORE: Instant = Instant.parse("2100-01-01T00:00:00Z")
        private val FIRST_PAGE = Cursor(
            index = null,
            limit = 20
        )
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

    @Autowired
    private lateinit var noteFacade: NoteFacade

    @Autowired
    private lateinit var noteDraftCommandService: NoteDraftCommandUseCase

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var guestNoteQueryRepository: GuestNoteQueryRepository

    @Autowired
    private lateinit var guestNoteCommandRepository: GuestNoteCommandRepository

    @Autowired
    private lateinit var guestNoteQueryService: GuestNoteQueryUseCase

    @Autowired
    private lateinit var guestNoteTransferQueryRepository: GuestNoteTransferQueryRepository

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var imageUploadQueryRepository: ImageUploadQueryRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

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

        val command = createSendCommand(fileIds = fileIds)
        val result = guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = result.guestNoteSeq
        )
        assertAll(
            { assertEquals(listOf(1, 2), images.map { it.sortOrder }) },
            { assertEquals(fileIds, images.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "업로드 주소만 발급받고 올리지 않은 사진을 첨부해 보내면 IMAGE_NOT_UPLOADED 예외가 발생하고 비회원 쪽지를 저장하지 않는다.")
    fun notUploadedPhotoGuestNoteSendRejectionTest() {
        val upload = issueUploads(count = 1)[0]

        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val exception = assertThrows<ImageTypeException> {
            guestNoteFacade.sendGuestNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }

        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        assertAll(
            { assertEquals(IMAGE_NOT_UPLOADED, exception.codeAndMessage) },
            { assertTrue(guestNotes.isEmpty()) },
            { assertEquals(1, unattachedImageUploadSeqs.size) }
        )
    }

    @Test
    @DisplayName(value = "임시 저장한 사진을 첨부해 보내면 비회원 쪽지 사진으로 옮기고 임시 저장을 삭제한다.")
    fun draftPhotoGuestNoteSendTest() {
        val uploads = issueAndPutUploads(count = 2)
        saveNoteDraft(fileIds = uploads.map { it.fileId })

        val command = createSendCommand(fileIds = listOf(uploads[1].fileId))
        val result = guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command.copy(draftId = DRAFT_ID)
        )

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = result.guestNoteSeq
        )
        val unusedUpload = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = SENDER_USER_SEQ,
            fileIds = listOf(uploads[0].fileId)
        ).single()
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        val noteDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT
        )
        assertAll(
            { assertEquals(listOf(uploads[1].fileId), images.map { it.fileId }) },
            { assertEquals(listOf(unusedUpload.seq), unattachedImageUploadSeqs) },
            { assertTrue(noteDrafts.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "임시 저장으로 비회원 쪽지를 보낸 뒤 같은 임시 저장을 다시 삭제해도 비회원 쪽지 사진은 남는다.")
    fun draftDeleteAfterGuestNoteSendTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        saveNoteDraft(fileIds = listOf(upload.fileId))
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val sent = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(draftId = DRAFT_ID)
        )

        noteDraftCommandService.deleteNoteDraft(
            tlUser = user,
            draftId = DRAFT_ID
        )

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = sent.guestNoteSeq
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        assertAll(
            { assertEquals(listOf(upload.fileId), images.map { it.fileId }) },
            { assertTrue(unattachedImageUploadSeqs.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 임시 저장 식별자로 보내면 그 임시 저장을 유지하고 비회원 쪽지를 저장한다.")
    fun otherUserDraftGuestNoteSendTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서연"
        )
        val noteDraftSaveCommand = NoteDraftSaveCommand(
            recipientUserSeq = null,
            content = "작성 중",
            signature = null,
            fileIds = emptyList(),
            savedAt = SENT_AT,
            draftId = DRAFT_ID
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = noteDraftSaveCommand
        )

        val command = createSendCommand(fileIds = emptyList())
        guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command.copy(draftId = DRAFT_ID)
        )

        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val noteDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            now = SENT_AT
        )
        assertAll(
            { assertEquals(1, guestNotes.size) },
            { assertEquals(listOf(DRAFT_ID), noteDrafts.map { it.draftId }) }
        )
    }

    @Test
    @DisplayName(value = "임시 저장 식별자 없이 임시 저장한 사진을 첨부해 보내면 IMAGE_ALREADY_USED 예외가 발생하고 임시 저장을 유지한다.")
    fun draftPhotoGuestNoteSendWithoutDraftIdTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        saveNoteDraft(fileIds = listOf(upload.fileId))

        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val exception = assertThrows<ImageTypeException> {
            guestNoteFacade.sendGuestNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }

        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val noteDraft = noteFacade.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = SENT_AT
        )
        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertTrue(guestNotes.isEmpty()) },
            { assertEquals(listOf(upload.fileId), noteDraft.photos.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "이미 사용한 사진이 섞여 발송에 실패하면 임시 저장과 임시 저장 사진을 유지한다.")
    fun draftRemainsAfterGuestNoteSendFailureTest() {
        val uploads = issueAndPutUploads(count = 2)
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val firstSendCommand = createSendCommand(fileIds = listOf(uploads[0].fileId))
        val firstSent = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = firstSendCommand
        )
        saveNoteDraft(fileIds = listOf(uploads[1].fileId))

        val exception = assertThrows<ImageTypeException> {
            val secondSendCommand = createSendCommand(fileIds = uploads.map { it.fileId })
            guestNoteFacade.sendGuestNote(
                tlUser = user,
                command = secondSendCommand.copy(draftId = DRAFT_ID)
            )
        }

        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val noteDraft = noteFacade.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = SENT_AT
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = firstSent.guestNoteSeq
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        assertAll(
            { assertEquals(IMAGE_ALREADY_USED, exception.codeAndMessage) },
            { assertEquals(listOf(firstSent.guestNoteSeq), guestNotes.map { it.guestNoteSeq }) },
            { assertEquals(listOf(uploads[0].fileId), images.map { it.fileId }) },
            { assertEquals(listOf(uploads[1].fileId), noteDraft.photos.map { it.fileId }) },
            { assertTrue(unattachedImageUploadSeqs.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "사진이 있는 같은 쪽지를 동시에 임시 저장하고 비회원에게 보내면 비회원 쪽지 사진만 남는다.")
    fun concurrentDraftSaveGuestNoteSendTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        saveNoteDraft(fileIds = listOf(upload.fileId))
        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val tasks: List<() -> Unit> = listOf(
            { saveNoteDraft(fileIds = listOf(upload.fileId)) },
            {
                guestNoteFacade.sendGuestNote(
                    tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                    command = command.copy(draftId = DRAFT_ID)
                )
                Unit
            }
        )

        val results = ConcurrencyExecutor.run(tasks = tasks)

        results[0].exceptionOrNull()?.let {
            assertEquals(IMAGE_ALREADY_USED, (it as ImageTypeException).codeAndMessage)
        }
        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = guestNotes.single().guestNoteSeq
        )
        val noteDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT
        )
        assertAll(
            { assertTrue(results[1].isSuccess) },
            { assertEquals(1, guestNotes.size) },
            { assertEquals(listOf(upload.fileId), images.map { it.fileId }) },
            { assertTrue(noteDrafts.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "같은 임시 저장 식별자로 다시 요청하면 새로 저장하지 않고 처음 생성한 링크와 만료 시각을 응답한다.")
    fun guestNoteSendRetryTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = listOf(upload.fileId)).copy(draftId = DRAFT_ID)
        val first = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )

        val second = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(sentAt = SENT_AT.plusSeconds(60))
        )

        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = first.guestNoteSeq
        )
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        assertAll(
            { assertEquals(first, second) },
            { assertEquals(1, guestNotes.size) },
            { assertEquals(listOf(upload.fileId), images.map { it.fileId }) },
            { assertTrue(unattachedImageUploadSeqs.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "다른 비밀번호로 다시 요청하면 잠긴 쪽지도 마지막에 입력한 비밀번호로만 열람할 수 있다.")
    fun guestNoteSendRetryPasswordTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        val first = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )
        repeat(times = MAX_FAILED_ATTEMPTS) {
            assertThrows<GuestNoteTypeException> {
                openGuestNote(
                    linkToken = first.linkToken,
                    password = "wrong1234"
                )
            }
        }

        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(password = "changed1234")
        )

        val exception = assertThrows<GuestNoteTypeException> {
            openGuestNote(
                linkToken = first.linkToken,
                password = command.password
            )
        }
        val opened = openGuestNote(
            linkToken = first.linkToken,
            password = "changed1234"
        )
        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertEquals(command.content, opened.content) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 설정한 쪽지를 같은 임시 저장 식별자로 비밀번호 없이 다시 요청하면 비밀번호를 삭제해 비밀번호 없이 열람할 수 있다.")
    fun guestNoteSendRetryPasswordRemovalTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        val first = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )

        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(password = null)
        )

        val opened = openGuestNote(
            linkToken = first.linkToken,
            password = null
        )
        val guestNote = guestNoteQueryRepository.findBySenderUserSeqAndDraftId(
            senderUserSeq = SENDER_USER_SEQ,
            draftId = DRAFT_ID
        )!!
        assertAll(
            { assertNull(guestNote.passwordHash) },
            { assertEquals(command.content, opened.content) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 없는 쪽지를 같은 임시 저장 식별자로 비밀번호와 함께 다시 요청하면 비밀번호 없이 열람할 때 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생한다.")
    fun guestNoteSendRetryPasswordAdditionTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        val first = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(password = null)
        )

        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )

        val exception = assertThrows<GuestNoteTypeException> {
            openGuestNote(
                linkToken = first.linkToken,
                password = null
            )
        }
        val opened = openGuestNote(
            linkToken = first.linkToken,
            password = command.password
        )
        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertEquals(command.content, opened.content) }
        )
    }

    @Test
    @DisplayName(value = "본문, 서명, 사진을 변경해 다시 요청하면 같은 링크에서 마지막에 작성한 내용을 열람한다.")
    fun guestNoteSendRetryContentTest() {
        val uploads = issueAndPutUploads(count = 2)
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = listOf(uploads[0].fileId)).copy(draftId = DRAFT_ID)
        val first = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )
        val noteDraftSaveCommand = NoteDraftSaveCommand(
            recipientUserSeq = null,
            content = "변경한 본문",
            signature = null,
            fileIds = listOf(uploads[1].fileId),
            savedAt = SENT_AT,
            draftId = DRAFT_ID
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = user,
            command = noteDraftSaveCommand
        )

        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(
                content = "변경한 본문",
                signature = "민서",
                fileIds = listOf(uploads[1].fileId)
            )
        )

        val opened = openGuestNote(
            linkToken = first.linkToken,
            password = command.password
        )
        val unusedUpload = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = SENDER_USER_SEQ,
            fileIds = listOf(uploads[0].fileId)
        ).single()
        val unattachedImageUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = UNATTACHED_CREATED_BEFORE,
            size = 10
        )
        val noteDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT
        )
        assertAll(
            { assertEquals("변경한 본문", opened.content) },
            { assertEquals("민서", opened.signature) },
            { assertEquals(listOf(uploads[1].fileId), opened.photos.map { it.fileId }) },
            { assertEquals(listOf(unusedUpload.seq), unattachedImageUploadSeqs) },
            { assertTrue(noteDrafts.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "받은 사람이 답장하기를 한 쪽지를 다시 요청하면 GUEST_NOTE_ALREADY_ACCEPTED 예외가 발생하고 기존 쪽지를 유지한다.")
    fun acceptedGuestNoteSendRetryTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서연"
        )
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        val first = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )
        val guestNoteAcceptCommand = GuestNoteAcceptCommand(
            linkToken = first.linkToken,
            password = command.password,
            acceptedAt = SENT_AT
        )
        guestNoteFacade.acceptGuestNote(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = guestNoteAcceptCommand
        )
        val savedGuestNote = guestNoteQueryRepository.findBySenderUserSeqAndDraftId(
            senderUserSeq = SENDER_USER_SEQ,
            draftId = DRAFT_ID
        )!!

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.sendGuestNote(
                tlUser = user,
                command = command.copy(content = "변경한 본문")
            )
        }

        val guestNote = guestNoteQueryRepository.findBySenderUserSeqAndDraftId(
            senderUserSeq = SENDER_USER_SEQ,
            draftId = DRAFT_ID
        )!!
        assertAll(
            { assertEquals(GUEST_NOTE_ALREADY_ACCEPTED, exception.codeAndMessage) },
            { assertEquals(savedGuestNote.seq, guestNote.seq) },
            { assertEquals(savedGuestNote.content, guestNote.content) },
            { assertEquals(savedGuestNote.signature, guestNote.signature) },
            { assertEquals(savedGuestNote.passwordHash, guestNote.passwordHash) },
            { assertEquals(savedGuestNote.linkToken, guestNote.linkToken) },
            { assertEquals(savedGuestNote.expiresAt, guestNote.expiresAt) }
        )
    }

    @Test
    @DisplayName(value = "답장하기의 비밀번호 확인 직후 쪽지가 변경되면 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 변경한 쪽지를 이관하지 않는다.")
    fun changedGuestNoteTransferRejectionTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서연"
        )
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        val sent = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )
        val verifiedPasswordHash = guestNoteQueryRepository.findBySenderUserSeqAndDraftId(
            senderUserSeq = SENDER_USER_SEQ,
            draftId = DRAFT_ID
        )!!.passwordHash
        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(
                content = "변경한 본문",
                password = "changed1234"
            )
        )

        val guestNoteTransferCommand = GuestNoteTransferCommand(
            guestNoteSeq = sent.guestNoteSeq,
            senderUserSeq = SENDER_USER_SEQ,
            verifiedPasswordHash = verifiedPasswordHash,
            acceptedAt = SENT_AT
        )
        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteCommandService.transferGuestNote(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = guestNoteTransferCommand
            )
        }

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertTrue(sentNotes.isEmpty()) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = OTHER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = OTHER_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "쪽지에 비밀번호가 없음을 확인한 직후 보낸 사람이 비밀번호를 설정하면 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 쪽지를 이관하지 않는다.")
    fun passwordAddedGuestNoteTransferRejectionTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서연"
        )
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        val sent = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(password = null)
        )
        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )

        val guestNoteTransferCommand = GuestNoteTransferCommand(
            guestNoteSeq = sent.guestNoteSeq,
            senderUserSeq = SENDER_USER_SEQ,
            verifiedPasswordHash = null,
            acceptedAt = SENT_AT
        )
        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteCommandService.transferGuestNote(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = guestNoteTransferCommand
            )
        }

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertNull(guestNoteTransferQueryRepository.findByGuestNoteSeq(guestNoteSeq = sent.guestNoteSeq)?.acceptedUserSeq) },
            { assertTrue(sentNotes.isEmpty()) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = OTHER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = OTHER_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "링크가 만료된 쪽지를 같은 임시 저장 식별자로 다시 요청하면 GUEST_NOTE_EXPIRED 예외가 발생한다.")
    fun expiredGuestNoteSendRetryTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = createSendCommand(fileIds = emptyList()).copy(draftId = DRAFT_ID)
        guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.sendGuestNote(
                tlUser = user,
                command = command.copy(sentAt = SENT_AT.plus(LINK_VALID_DURATION))
            )
        }

        assertEquals(GUEST_NOTE_EXPIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "같은 임시 저장 식별자로 동시에 두 번 요청하면 비회원 쪽지를 하나만 저장하고 같은 링크를 응답한다.")
    fun concurrentGuestNoteSendRetryTest() {
        val upload = issueAndPutUploads(count = 1)[0]
        val command = createSendCommand(fileIds = listOf(upload.fileId))
        val tasks = (1..2).map {
            {
                guestNoteFacade.sendGuestNote(
                    tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                    command = command.copy(draftId = DRAFT_ID)
                )
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)

        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = guestNotes.single().guestNoteSeq
        )
        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(1, results.map { it.getOrNull()?.linkToken }.distinct().size) },
            { assertEquals(1, guestNotes.size) },
            { assertEquals(1, images.size) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 같은 임시 저장 식별자로 요청하면 서로 다른 비회원 쪽지로 저장한다.")
    fun otherUserSameDraftIdGuestNoteSendTest() {
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서연"
        )

        val command = createSendCommand(fileIds = emptyList())
        val results = listOf(SENDER_USER_SEQ, OTHER_USER_SEQ).map {
            guestNoteFacade.sendGuestNote(
                tlUser = createThanksLetterUser(userSeq = it),
                command = command.copy(draftId = DRAFT_ID)
            )
        }

        val senderGuestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        val otherGuestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = FIRST_PAGE,
            now = SENT_AT
        )
        assertAll(
            { assertNotEquals(results[0].linkToken, results[1].linkToken) },
            { assertEquals(listOf(results[0].guestNoteSeq), senderGuestNotes.map { it.guestNoteSeq }) },
            { assertEquals(listOf(results[1].guestNoteSeq), otherGuestNotes.map { it.guestNoteSeq }) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자의 같은 임시 저장 식별자를 두 번 저장하면 데이터베이스가 거절한다.")
    fun guestNoteSenderDraftUniqueTest() {
        val command = createSendCommand(fileIds = emptyList())
        guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command.copy(draftId = DRAFT_ID)
        )
        val duplicatedGuestNote = GuestNoteJpaEntity(
            senderUserSeq = SENDER_USER_SEQ,
            draftId = DRAFT_ID,
            content = command.content,
            signature = command.signature,
            passwordHash = null,
            linkToken = DUPLICATED_LINK_TOKEN,
            expiresAt = LocalDateTime.ofInstant(SENT_AT.plus(LINK_VALID_DURATION), UTC)
        )

        val exception = assertThrows<DataIntegrityViolationException> {
            transactionTemplate.executeWithoutResult { guestNoteCommandRepository.save(guestNote = duplicatedGuestNote) }
        }

        assertTrue(exception.mostSpecificCause.message!!.contains("uk_guest_note_sender_draft"))
    }

    private fun openGuestNote(
        linkToken: String,
        password: String?
    ): GuestNoteOpenResultDto {
        val command = GuestNoteOpenCommand(
            linkToken = linkToken,
            password = password,
            openedAt = SENT_AT
        )
        return guestNoteFacade.openGuestNote(command = command)
    }

    private fun saveNoteDraft(fileIds: List<String>) {
        val command = NoteDraftSaveCommand(
            recipientUserSeq = null,
            content = "작성 중",
            signature = null,
            fileIds = fileIds,
            savedAt = SENT_AT,
            draftId = DRAFT_ID
        )
        noteFacade.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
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
