package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_SENT
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NoteDraftPolicy.MAX_COUNT
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 쪽지 임시 저장 통합 테스트")
internal class NoteDraftCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val OTHER_DRAFT_ID = "7cd31c1b-787d-4691-9d24-7764b9a39015"
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
        private const val USER_LOCK_KEY_PREFIX = "lock:user:"
        private const val LOCK_HOLD_MILLIS = 500L
        private const val LOCK_WAIT_SECONDS = 5L
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 12, 1, 12, 0)
        private val SAVED_AT: Instant = Instant.parse("2026-12-05T12:00:00Z")
    }

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteDraftCommandService: NoteDraftCommandUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var imageUploadQueryRepository: ImageUploadQueryRepository

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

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
    }

    @Test
    @DisplayName(value = "받는 사람 없이 임시 저장하면 본문과 서명, 저장 시각을 저장한다.")
    fun noteDraftFirstSaveTest() {
        val command = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SAVED_AT
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = SAVED_AT
        )

        assertAll(
            { assertEquals(1, drafts.size) },
            { assertEquals(null, draft.recipientUserSeq) },
            { assertEquals(CONTENT, draft.content) },
            { assertEquals(SIGNATURE, draft.signature) },
            { assertEquals(LocalDateTime.ofInstant(SAVED_AT, UTC), draft.savedAt) }
        )
    }

    @Test
    @DisplayName(value = "같은 쪽지를 다시 임시 저장하면 기존 내용을 덮어쓰고 1개만 남는다.")
    fun noteDraftOverwriteTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val draftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = "이전 본문",
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SAVED_AT
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )

        val command = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = null,
            fileIds = emptyList(),
            savedAt = SAVED_AT.plus(Duration.ofMinutes(1))
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = SAVED_AT
        )

        assertAll(
            { assertEquals(1, drafts.size) },
            { assertEquals(RECIPIENT_USER_SEQ, draft.recipientUserSeq) },
            { assertEquals(CONTENT, draft.content) },
            { assertEquals(null, draft.signature) },
            { assertEquals(LocalDateTime.ofInstant(SAVED_AT.plus(Duration.ofMinutes(1)), UTC), draft.savedAt) }
        )
    }

    @Test
    @DisplayName(value = "한 사용자가 다른 쪽지를 임시 저장하면 두 개 모두 남는다.")
    fun noteDraftMultipleSaveTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)

        listOf(DRAFT_ID, OTHER_DRAFT_ID).forEach {
            val command = NoteDraftSaveCommand(
                draftId = it,
                recipientUserSeq = null,
                content = CONTENT,
                signature = SIGNATURE,
                fileIds = emptyList(),
                savedAt = SAVED_AT
            )
            noteDraftCommandService.saveNoteDraft(
                tlUser = user,
                command = command
            )
        }
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = user,
            now = SAVED_AT
        )

        assertEquals(listOf(OTHER_DRAFT_ID, DRAFT_ID), drafts.map { it.draftId })
    }

    @Test
    @DisplayName(value = "임시 저장이 20개인 사용자가 새 쪽지를 저장하면 NOTE_DRAFT_LIMIT_EXCEEDED 예외가 발생한다.")
    fun noteDraftLimitExceededTest() {
        insertNoteDrafts(userSeq = SENDER_USER_SEQ, count = MAX_COUNT.toInt(), savedAt = SAVED_AT)

        val command = createDraftSaveCommand(draftId = DRAFT_ID)
        val exception = assertThrows<NoteTypeException> {
            noteDraftCommandService.saveNoteDraft(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )

        assertEquals(NOTE_DRAFT_LIMIT_EXCEEDED, exception.codeAndMessage)
        assertEquals(MAX_COUNT.toInt(), drafts.size)
    }

    @Test
    @DisplayName(value = "임시 저장이 20개인 사용자가 저장한 쪽지를 다시 저장하면 덮어쓴다.")
    fun noteDraftOverwriteAtLimitTest() {
        insertNoteDrafts(userSeq = SENDER_USER_SEQ, count = MAX_COUNT.toInt() - 1, savedAt = SAVED_AT)
        val draftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = "이전 본문",
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SAVED_AT
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )

        val command = createDraftSaveCommand(draftId = DRAFT_ID)
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = SAVED_AT
        )

        assertAll(
            { assertEquals(MAX_COUNT.toInt(), drafts.size) },
            { assertEquals(CONTENT, draft.content) }
        )
    }

    @Test
    @DisplayName(value = "저장한 지 90일이 지난 임시 저장은 개수에 포함하지 않는다.")
    fun expiredNoteDraftNotCountedTest() {
        insertNoteDrafts(userSeq = SENDER_USER_SEQ, count = MAX_COUNT.toInt() - 1, savedAt = SAVED_AT)
        val draftSaveCommand = NoteDraftSaveCommand(
            draftId = OTHER_DRAFT_ID,
            recipientUserSeq = null,
            content = "만료된 본문",
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SAVED_AT.minus(Duration.ofDays(90))
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )

        val command = createDraftSaveCommand(draftId = DRAFT_ID)
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT.minus(Duration.ofDays(1))
        )

        assertEquals(MAX_COUNT.toInt() + 1, drafts.size)
    }

    @Test
    @DisplayName(value = "다른 사용자의 임시 저장은 개수에 포함하지 않는다.")
    fun otherUserNoteDraftNotCountedTest() {
        insertNoteDrafts(userSeq = RECIPIENT_USER_SEQ, count = MAX_COUNT.toInt(), savedAt = SAVED_AT)

        val command = createDraftSaveCommand(draftId = DRAFT_ID)
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val senderDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )
        val recipientDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            now = SAVED_AT
        )

        assertAll(
            { assertEquals(listOf(DRAFT_ID), senderDrafts.map { it.draftId }) },
            { assertEquals(MAX_COUNT.toInt(), recipientDrafts.size) }
        )
    }

    @Test
    @DisplayName(value = "내 임시 저장과 사진 연결만 삭제하며 다시 요청해도 성공한다.")
    fun deleteOnlyOwnDraftTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val fileIds = listOf("0193a1b2-c3d4-7e5f-8a6b-000000000001", "0193a1b2-c3d4-7e5f-8a6b-000000000002")
        val imageUploadCreateCommands = fileIds.map {
            ImageUploadCreateCommand(
                fileId = it,
                objectKey = "notes/$it.png",
                contentType = "image/png",
                fileSize = 10L
            )
        }
        imageCommandService.createImageUploads(
            userSeq = SENDER_USER_SEQ,
            commands = imageUploadCreateCommands
        )
        val (ownFileId, sentFileId) = fileIds
        val draftSaveCommand = createDraftSaveCommand(draftId = DRAFT_ID)
        noteDraftCommandService.saveNoteDraft(
            tlUser = user,
            command = draftSaveCommand.copy(fileIds = listOf(ownFileId))
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = draftSaveCommand
        )
        val ownDraft = noteQueryService.findNoteDraftByDraftId(
            tlUser = user,
            draftId = DRAFT_ID,
            now = SAVED_AT
        )
        val imageAttachCommand = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = ownDraft.noteDraftSeq,
            fileIds = listOf(sentFileId)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = imageAttachCommand
        )

        noteDraftCommandService.deleteNoteDraft(tlUser = user, draftId = DRAFT_ID)
        noteDraftCommandService.deleteNoteDraft(tlUser = user, draftId = DRAFT_ID)

        val ownDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = user,
            now = SAVED_AT
        )
        val recipientDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            now = SAVED_AT
        )
        val draftImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = ownDraft.noteDraftSeq
        )
        val noteImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = ownDraft.noteDraftSeq
        )
        val ownUploads = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = SENDER_USER_SEQ,
            fileIds = listOf(ownFileId)
        )
        val unattachedUploadSeqs = imageQueryService.findUnattachedImageUploadSeqs(
            afterSeq = 0L,
            createdBefore = Instant.now().plus(Duration.ofDays(1)),
            size = 10
        )

        assertAll(
            { assertTrue(ownDrafts.isEmpty()) },
            { assertEquals(listOf(DRAFT_ID), recipientDrafts.map { it.draftId }) },
            { assertTrue(draftImages.isEmpty()) },
            { assertEquals(listOf(sentFileId), noteImages.map { it.fileId }) },
            { assertEquals(listOf(ownUploads.single().seq), unattachedUploadSeqs) }
        )
    }

    @Test
    @DisplayName(value = "지정한 임시 저장만 삭제하고 같은 사용자의 다른 임시 저장은 남긴다.")
    fun deleteSpecifiedDraftOnlyTest() {
        val firstDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = firstDraftSaveCommand
        )
        val secondDraftSaveCommand = NoteDraftSaveCommand(
            draftId = OTHER_DRAFT_ID,
            recipientUserSeq = null,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = secondDraftSaveCommand
        )
        val thirdDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = thirdDraftSaveCommand
        )

        noteDraftCommandService.deleteNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID
        )

        val senderDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )
        val recipientDrafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            now = SAVED_AT
        )

        assertAll(
            { assertEquals(listOf(OTHER_DRAFT_ID), senderDrafts.map { it.draftId }) },
            { assertEquals(listOf(DRAFT_ID), recipientDrafts.map { it.draftId }) }
        )
    }

    @Test
    @DisplayName(value = "없는 임시 저장을 삭제해도 오류 없이 다른 임시 저장은 남긴다.")
    fun deleteMissingDraftTest() {
        val draftSaveCommand = NoteDraftSaveCommand(
            draftId = OTHER_DRAFT_ID,
            recipientUserSeq = null,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )

        noteDraftCommandService.deleteNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID
        )
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )

        assertEquals(listOf(OTHER_DRAFT_ID), drafts.map { it.draftId })
    }

    @Test
    @DisplayName(value = "임시 저장이 없는 사용자가 동시에 두 번 저장해도 오류 없이 1개만 남는다.")
    fun concurrentNoteDraftFirstSaveTest() {
        val tasks = (1..2).map { index ->
            {
                val command = NoteDraftSaveCommand(
                    draftId = DRAFT_ID,
                    recipientUserSeq = null,
                    content = "본문 $index",
                    signature = null,
                    fileIds = emptyList(),
                    savedAt = SAVED_AT
                )
                noteDraftCommandService.saveNoteDraft(
                    tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                    command = command
                )
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )

        assertAll(
            { assertTrue(results.all { it.isSuccess }) },
            { assertEquals(1, drafts.size) }
        )
    }

    @Test
    @DisplayName(value = "발송이 먼저 끝나면 뒤늦게 도착한 임시 저장으로 쪽지가 다시 생기지 않는다.")
    fun lateDraftAfterSendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val delayedSave = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SAVED_AT
        )
        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        noteCommandService.sendNote(
            tlUser = user,
            command = command.copy(draftId = DRAFT_ID)
        )

        val exception = assertThrows<NoteTypeException> {
            noteDraftCommandService.saveNoteDraft(tlUser = user, command = delayedSave)
        }
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = user,
            now = SAVED_AT
        )

        assertEquals(NOTE_ALREADY_SENT, exception.codeAndMessage)
        assertTrue(drafts.isEmpty())
    }

    @Test
    @DisplayName(value = "자기 자신이나 친구가 아닌 사람을 받는 사람으로 임시 저장할 수 없다.")
    fun invalidDraftRecipientTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = SENDER_USER_SEQ,
            content = CONTENT,
            signature = null,
            fileIds = emptyList(),
            savedAt = SAVED_AT
        )
        val self = assertThrows<CommonException> {
            noteDraftCommandService.saveNoteDraft(tlUser = user, command = command)
        }
        val stranger = assertThrows<CommonException> {
            noteDraftCommandService.saveNoteDraft(tlUser = user, command = command.copy(recipientUserSeq = RECIPIENT_USER_SEQ))
        }
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = user,
            now = SAVED_AT
        )

        assertEquals(BAD_REQUEST, self.codeAndMessage)
        assertEquals(FORBIDDEN, stranger.codeAndMessage)
        assertTrue(drafts.isEmpty())
    }

    @Test
    @DisplayName(value = "같은 쪽지를 동시에 처음 저장하고 발송하면 발송한 쪽지만 남는다.")
    fun concurrentDraftSendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val noteDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = null,
            fileIds = emptyList(),
            savedAt = SAVED_AT
        )
        val sendCommand = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        val tasks: List<() -> Unit> = listOf(
            {
                noteDraftCommandService.saveNoteDraft(
                    tlUser = user,
                    command = noteDraftSaveCommand
                )
            },
            {
                noteCommandService.sendNote(
                    tlUser = user,
                    command = sendCommand.copy(draftId = DRAFT_ID)
                )
                Unit
            }
        )

        val results = ConcurrencyExecutor.run(tasks = tasks)
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = user,
            cursor = cursor
        )
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = user,
            now = SAVED_AT
        )

        results.mapNotNull { it.exceptionOrNull() }.forEach {
            assertEquals(NOTE_ALREADY_SENT, (it as NoteTypeException).codeAndMessage)
        }
        assertEquals(1, notes.size)
        assertTrue(drafts.isEmpty())
    }

    @Test
    @DisplayName(value = "임시 저장이 19개인 사용자가 서로 다른 쪽지를 동시에 저장하면 하나만 저장하고 나머지는 NOTE_DRAFT_LIMIT_EXCEEDED 예외가 발생한다.")
    fun concurrentNoteDraftLimitTest() {
        insertNoteDrafts(userSeq = SENDER_USER_SEQ, count = MAX_COUNT.toInt() - 1, savedAt = SAVED_AT)
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val tasks = listOf(DRAFT_ID, OTHER_DRAFT_ID).map {
            {
                val command = createDraftSaveCommand(draftId = it)
                noteDraftCommandService.saveNoteDraft(
                    tlUser = user,
                    command = command
                )
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = user,
            now = SAVED_AT
        )

        val failure = results.single { it.isFailure }.exceptionOrNull()
        assertAll(
            { assertEquals(NOTE_DRAFT_LIMIT_EXCEEDED, (failure as NoteTypeException).codeAndMessage) },
            { assertEquals(MAX_COUNT.toInt(), drafts.size) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자의 탈퇴가 사용자 분산 락을 잡고 있으면 임시 저장은 락을 기다린 뒤 FORBIDDEN 예외가 발생한다.")
    fun noteDraftSaveWaitsForWithdrawalTest() {
        val lock = redissonClient.getLock("$USER_LOCK_KEY_PREFIX$SENDER_USER_SEQ")
        lock.lock()
        val command = createDraftSaveCommand(draftId = DRAFT_ID)
        val saving = CompletableFuture.supplyAsync {
            runCatching {
                noteDraftCommandService.saveNoteDraft(
                    tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                    command = command
                )
            }
        }
        Thread.sleep(LOCK_HOLD_MILLIS)
        val waiting = !saving.isDone
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ))
        lock.unlock()

        val failure = saving.get(LOCK_WAIT_SECONDS, SECONDS).exceptionOrNull()
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )

        assertAll(
            { assertTrue(waiting) },
            { assertEquals(FORBIDDEN, (failure as CommonException).codeAndMessage) },
            { assertTrue(drafts.isEmpty()) }
        )
    }

    private fun createDraftSaveCommand(draftId: String): NoteDraftSaveCommand {
        return NoteDraftSaveCommand(
            draftId = draftId,
            recipientUserSeq = null,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SAVED_AT
        )
    }

    private fun insertNoteDrafts(
        userSeq: Long,
        count: Int,
        savedAt: Instant
    ) {
        repeat(times = count) {
            val draftSaveCommand = NoteDraftSaveCommand(
                draftId = "00000000-0000-4000-8000-%012d".format(it + 1),
                recipientUserSeq = null,
                content = CONTENT,
                signature = SIGNATURE,
                fileIds = emptyList(),
                savedAt = savedAt
            )
            noteDraftCommandService.saveNoteDraft(
                tlUser = createThanksLetterUser(userSeq = userSeq),
                command = draftSaveCommand
            )
        }
    }

    private fun createSendCommand(recipientUserSeq: Long): NoteSendCommand {
        return NoteSendCommand(
            recipientUserSeq = recipientUserSeq,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList()
        )
    }
}
