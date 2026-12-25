package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_REPORTED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_SENT
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NoteDraftPolicy.MAX_COUNT
import com.thanksletter.domain.note.NoteReportReason
import com.thanksletter.domain.note.NoteReportReason.ETC
import com.thanksletter.domain.note.NoteReportReason.HARASSMENT
import com.thanksletter.domain.note.NoteReportStatus.DISMISSED
import com.thanksletter.domain.note.NoteReportStatus.RECEIVED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteReportCommandRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 쪽지 발송, 읽음 처리, 삭제, 복원, 영구 삭제, 휴지통 비우기, 임시 저장, 신고 통합 테스트")
internal class NoteCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val OTHER_DRAFT_ID = "7cd31c1b-787d-4691-9d24-7764b9a39015"
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
        private const val MISSING_NOTE_SEQ = 999L
        private const val USER_LOCK_KEY_PREFIX = "lock:user:"
        private const val LOCK_HOLD_MILLIS = 500L
        private const val LOCK_WAIT_SECONDS = 5L
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 12, 1, 12, 0)
        private val READ_AT: Instant = Instant.parse("2026-12-02T12:00:00.600Z")
        private val STORED_READ_AT: LocalDateTime = LocalDateTime.of(2026, 12, 2, 12, 0)
        private val TRASHED_AT: Instant = Instant.parse("2026-12-03T12:00:00.600Z")
        private val STORED_TRASHED_AT: LocalDateTime = LocalDateTime.of(2026, 12, 3, 12, 0)
        private val RESTORED_AT: Instant = Instant.parse("2026-12-10T00:00:00Z")
        private val DELETED_AT: Instant = Instant.parse("2026-12-04T12:00:00Z")
        private val SAVED_AT: Instant = Instant.parse("2026-12-05T12:00:00Z")
        private val REPORTED_AT: Instant = Instant.parse("2026-12-06T12:00:00Z")
    }

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var noteCommandRepository: NoteCommandRepository

    @Autowired
    private lateinit var noteReportCommandRepository: NoteReportCommandRepository

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var imageUploadQueryRepository: ImageUploadQueryRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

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
    @DisplayName(value = "친구에게 쪽지를 보내면 본문과 서명이 저장된다.")
    fun noteSendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )

        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        val noteSeq = noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = cursor
        )
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = SAVED_AT
        )

        assertAll(
            { assertEquals(listOf(noteSeq), notes.map { it.noteSeq }) },
            { assertEquals(RECIPIENT_USER_SEQ, note.recipientUserSeq) },
            { assertEquals(CONTENT, note.content) },
            { assertEquals(SIGNATURE, note.signature) }
        )
    }

    @Test
    @DisplayName(value = "쪽지를 보내면 보낸 사람의 임시 저장만 삭제하고 받는 사람의 임시 저장은 남긴다.")
    fun noteSendDraftDeleteTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val firstDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "작성 중",
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = firstDraftSaveCommand
        )
        val secondDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = "받는 사람이 작성 중",
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = secondDraftSaveCommand
        )

        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command.copy(draftId = DRAFT_ID)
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
            { assertTrue(senderDrafts.isEmpty()) },
            { assertEquals(listOf(DRAFT_ID), recipientDrafts.map { it.draftId }) }
        )
    }

    @Test
    @DisplayName(value = "자기 자신에게 쪽지를 보내면 BAD_REQUEST 예외가 발생한다.")
    fun selfNoteRejectionTest() {
        val command = createSendCommand(recipientUserSeq = SENDER_USER_SEQ)
        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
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
            { assertEquals(BAD_REQUEST, exception.codeAndMessage) },
            { assertTrue(notes.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자에게 쪽지를 보내면 FORBIDDEN 예외가 발생한다.")
    fun notFriendNoteRejectionTest() {
        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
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
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(notes.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "친구를 삭제한 사용자에게 쪽지를 보내면 FORBIDDEN 예외가 발생한다.")
    fun deletedFriendNoteRejectionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = RECIPIENT_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = friendDeleteCommand
        )

        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단해 친구 관계가 삭제되었으면 FORBIDDEN 예외가 발생한다.")
    fun blockedByRecipientNoteRejectionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = RECIPIENT_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = friendDeleteCommand
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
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
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(notes.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 친구에게 쪽지를 보내면 FORBIDDEN 예외가 발생한다.")
    fun withdrawnFriendNoteRejectionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ))

        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 사람이 12시 0분 0.6초에 처음 읽음 처리하면 읽은 시각을 12시 0분 0초로 저장한다.")
    fun receivedNoteFirstReadTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)

        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertEquals(STORED_READ_AT, note.readAt)
    }

    @Test
    @DisplayName(value = "이미 읽은 쪽지를 1시간 뒤 다시 읽음 처리하면 처음 읽은 시각을 유지한다.")
    fun receivedNoteReReadTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )

        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT.plus(Duration.ofHours(1))
        )
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertEquals(STORED_READ_AT, note.readAt)
    }

    @Test
    @DisplayName(value = "받은 사람이 읽은 쪽지를 안 읽음 처리하면 읽은 시각을 지운다.")
    fun receivedNoteUnreadTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )

        noteCommandService.unreadReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            unreadAt = READ_AT.plus(Duration.ofHours(1))
        )
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertNull(note.readAt)
    }

    @Test
    @DisplayName(value = "안 읽음 처리한 쪽지를 다시 읽음 처리하면 다시 읽은 시각을 저장한다.")
    fun receivedNoteReadAfterUnreadTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )
        val tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)

        noteCommandService.unreadReceivedNote(
            tlUser = tlUser,
            noteSeq = noteSeq,
            unreadAt = READ_AT
        )
        noteCommandService.readReceivedNote(
            tlUser = tlUser,
            noteSeq = noteSeq,
            readAt = READ_AT.plus(Duration.ofHours(1))
        )
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertEquals(STORED_READ_AT.plusHours(1), note.readAt)
    }

    @Test
    @DisplayName(value = "보낸 사람이 안 읽음 처리하면 NOTE_NOT_FOUND 예외가 발생하고 읽은 시각을 유지한다.")
    fun senderReceivedNoteUnreadRejectionTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )

        val exception = assertThrows<NoteTypeException> {
            noteCommandService.unreadReceivedNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                noteSeq = noteSeq,
                unreadAt = READ_AT
            )
        }
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(STORED_READ_AT, note.readAt) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 읽음 처리하면 NOTE_NOT_FOUND 예외가 발생하고 읽은 시각을 저장하지 않는다.")
    fun senderReceivedNoteReadRejectionTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)

        val exception = assertThrows<NoteTypeException> {
            noteCommandService.readReceivedNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                noteSeq = noteSeq,
                readAt = READ_AT
            )
        }
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertNull(note.readAt) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 그 사람이 보낸 쪽지를 읽음 처리할 때 NOTE_NOT_FOUND 예외가 발생하고 읽은 시각을 저장하지 않는다.")
    fun blockedSenderNoteReadRejectionTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        val command = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        val exception = assertThrows<NoteTypeException> {
            noteCommandService.readReceivedNote(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = noteSeq,
                readAt = READ_AT
            )
        }
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertNull(note.readAt) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람의 차단을 해제했으면 그 사람이 보낸 쪽지를 다시 읽음 처리할 수 있다.")
    fun unblockedSenderNoteReadTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        val command = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            blockedUserSeq = SENDER_USER_SEQ
        )

        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = READ_AT
        )

        assertEquals(STORED_READ_AT, note.readAt)
    }

    @Test
    @DisplayName(value = "없는 쪽지를 읽음 처리하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun missingNoteReadRejectionTest() {
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.readReceivedNote(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = MISSING_NOTE_SEQ,
                readAt = READ_AT
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 쪽지 두 개를 12시 0분 0.6초에 삭제하면 두 쪽지 모두 휴지통으로 옮긴 시각을 12시 0분 0초로 저장한다.")
    fun receivedNotesTrashTest() {
        val noteSeqs = insertReceivedNotes(count = 2)

        val command = NoteRemoveCommand(
            noteSeqs = noteSeqs,
            trashedAt = TRASHED_AT
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val trashNotes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor,
            now = TRASHED_AT
        )

        assertEquals(noteSeqs.reversed().map { it to STORED_TRASHED_AT }, trashNotes.map { it.noteSeq to it.trashedAt })
    }

    @Test
    @DisplayName(value = "이미 휴지통에 있는 쪽지를 하루 뒤 다시 삭제하면 처음 옮긴 시각을 유지한다.")
    fun trashedNoteReTrashTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]
        val firstNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = firstNoteRemoveCommand
        )

        val secondNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT.plus(Duration.ofDays(1))
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = secondNoteRemoveCommand
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val trashNotes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor,
            now = TRASHED_AT
        )

        assertEquals(STORED_TRASHED_AT, trashNotes.single().trashedAt)
    }

    @Test
    @DisplayName(value = "내가 보낸 쪽지가 섞여 있으면 NOTE_NOT_FOUND 예외가 발생하고 받은 쪽지도 휴지통으로 옮기지 않는다.")
    fun sentNoteMixedTrashRejectionTest() {
        val receivedNoteSeq = insertReceivedNotes(count = 1)[0]
        val sentNoteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = RECIPIENT_USER_SEQ,
            recipientUserSeq = SENDER_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val sentNoteSeq = noteCommandService.createNoteByGuestNote(command = sentNoteCreateCommand)

        val command = NoteRemoveCommand(
            noteSeqs = listOf(receivedNoteSeq, sentNoteSeq),
            trashedAt = TRASHED_AT
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.removeReceivedNotes(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                command = command
            )
        }
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(receivedNoteSeq), receivedNotes.map { it.noteSeq }) }
        )
    }

    @Test
    @DisplayName(value = "없는 쪽지가 섞여 있으면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun missingNoteMixedTrashRejectionTest() {
        val receivedNoteSeq = insertReceivedNotes(count = 1)[0]

        val command = NoteRemoveCommand(
            noteSeqs = listOf(receivedNoteSeq, MISSING_NOTE_SEQ),
            trashedAt = TRASHED_AT
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.removeReceivedNotes(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                command = command
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "읽은 쪽지를 삭제하면 휴지통으로 옮긴 시각만 저장하고 읽은 시각은 유지한다.")
    fun readNoteRemoveTest() {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )

        val command = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val trashNotes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor,
            now = TRASHED_AT
        )
        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = TRASHED_AT
        )

        assertAll(
            { assertEquals(STORED_TRASHED_AT, trashNotes.single().trashedAt) },
            { assertEquals(STORED_READ_AT, note.readAt) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 그 사람이 보낸 쪽지를 삭제할 때 NOTE_NOT_FOUND 예외가 발생하고 휴지통으로 옮기지 않는다.")
    fun blockedSenderNoteRemoveRejectionTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.removeReceivedNotes(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                command = command
            )
        }
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            blockedUserSeq = SENDER_USER_SEQ
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(noteSeq), receivedNotes.map { it.noteSeq }) }
        )
    }

    @Test
    @DisplayName(value = "휴지통 쪽지 두 개를 복원하면 두 쪽지 모두 휴지통으로 옮긴 시각을 비운다.")
    fun trashNotesRestoreTest() {
        val noteSeqs = insertTrashNotes(count = 2)

        val command = NoteRestoreCommand(
            noteSeqs = noteSeqs,
            restoredAt = RESTORED_AT
        )
        noteCommandService.restoreTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )

        assertEquals(noteSeqs.reversed(), receivedNotes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "이미 복원한 받은 쪽지가 섞여 있어도 예외 없이 휴지통 쪽지를 복원한다.")
    fun restoredNoteMixedRestoreTest() {
        val trashNoteSeq = insertTrashNotes(count = 1)[0]
        val restoredNoteSeq = insertReceivedNotes(count = 1)[0]

        val command = NoteRestoreCommand(
            noteSeqs = listOf(trashNoteSeq, restoredNoteSeq),
            restoredAt = RESTORED_AT
        )
        noteCommandService.restoreTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(restoredNoteSeq, trashNoteSeq), receivedNotes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "같은 복원 요청을 두 번 전송해도 예외 없이 복원한 상태를 유지한다.")
    fun repeatedRestoreTest() {
        val noteSeqs = insertTrashNotes(count = 2)
        val command = NoteRestoreCommand(
            noteSeqs = noteSeqs,
            restoredAt = RESTORED_AT
        )
        noteCommandService.restoreTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        noteCommandService.restoreTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )

        assertEquals(noteSeqs.reversed(), receivedNotes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "휴지통으로 옮긴 지 30일이 된 쪽지를 복원하면 NOTE_NOT_FOUND 예외가 발생하고 복원하지 않는다.")
    fun expiredTrashNoteRestoreRejectionTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]
        val expiredTrashedAt = LocalDateTime.of(2026, 11, 10, 0, 0)
        val noteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = expiredTrashedAt.toInstant(UTC)
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )

        val command = NoteRestoreCommand(
            noteSeqs = listOf(noteSeq),
            restoredAt = RESTORED_AT
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.restoreTrashNotes(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                command = command
            )
        }
        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val trashNotes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor,
            now = RESTORED_AT.minus(Duration.ofDays(1))
        )

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(expiredTrashedAt, trashNotes.single().trashedAt) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 휴지통 쪽지를 복원하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun otherUserTrashNoteRestoreRejectionTest() {
        val trashNoteSeq = insertTrashNotes(count = 1)[0]

        val command = NoteRestoreCommand(
            noteSeqs = listOf(trashNoteSeq),
            restoredAt = RESTORED_AT
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.restoreTrashNotes(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                command = command
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "휴지통 쪽지 두 개를 영구 삭제하면 받은 사람의 삭제 시각만 저장하고 쪽지 행은 남긴다.")
    fun trashNotesPermanentDeleteTest() {
        val noteSeqs = insertTrashNotes(count = 2)

        val command = NotePermanentDeleteCommand(
            noteSeqs = noteSeqs,
            deletedAt = DELETED_AT
        )
        noteCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = cursor
        )
        val deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        assertAll(
            { assertEquals(listOf(deletedAt, deletedAt), noteSeqs.map { findNoteRecipientDeletedAt(noteSeq = it) }) },
            { assertEquals(noteSeqs.reversed(), sentNotes.map { it.noteSeq }) }
        )
    }

    @Test
    @DisplayName(value = "휴지통에 없는 받은 쪽지를 영구 삭제하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun notTrashedNotePermanentDeleteRejectionTest() {
        val receivedNoteSeq = insertReceivedNotes(count = 1)[0]

        val command = NotePermanentDeleteCommand(
            noteSeqs = listOf(receivedNoteSeq),
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.deleteTrashNotes(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(null, findNoteRecipientDeletedAt(noteSeq = receivedNoteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "이미 영구 삭제한 쪽지를 하루 뒤 다시 영구 삭제해도 예외 없이 처음 삭제한 시각을 유지한다.")
    fun deletedNotePermanentDeleteTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]
        val firstNoteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(noteSeq),
            deletedAt = DELETED_AT
        )
        noteCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = firstNoteDeleteCommand
        )

        val secondNoteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(noteSeq),
            deletedAt = DELETED_AT.plus(Duration.ofDays(1))
        )
        noteCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = secondNoteDeleteCommand
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findNoteRecipientDeletedAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "영구 삭제한 쪽지를 열람하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun deletedNoteReadRejectionTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]
        val noteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(noteSeq),
            deletedAt = DELETED_AT
        )
        noteCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteDeleteCommand
        )

        val exception = assertThrows<NoteTypeException> {
            noteCommandService.readReceivedNote(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = noteSeq,
                readAt = READ_AT
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "휴지통을 비우면 내 휴지통 쪽지만 영구 삭제하고 받은 쪽지와 다른 사용자의 휴지통 쪽지는 그대로 둔다.")
    fun trashEmptyTest() {
        val trashNoteSeqs = insertTrashNotes(count = 2)
        val receivedNoteSeq = insertReceivedNotes(count = 1)[0]
        val otherTrashNoteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = RECIPIENT_USER_SEQ,
            recipientUserSeq = SENDER_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val otherTrashNoteSeq = noteCommandService.createNoteByGuestNote(command = otherTrashNoteCreateCommand)
        val otherTrashNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(otherTrashNoteSeq),
            trashedAt = TRASHED_AT
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = otherTrashNoteRemoveCommand
        )

        noteCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            deletedAt = DELETED_AT
        )

        val deletedAt = LocalDateTime.ofInstant(DELETED_AT, UTC)
        assertAll(
            { assertEquals(listOf(deletedAt, deletedAt), trashNoteSeqs.map { findNoteRecipientDeletedAt(noteSeq = it) }) },
            { assertEquals(null, findNoteRecipientDeletedAt(noteSeq = receivedNoteSeq)) },
            { assertEquals(null, findNoteRecipientDeletedAt(noteSeq = otherTrashNoteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "이미 영구 삭제한 휴지통 쪽지는 휴지통을 비워도 처음 삭제한 시각을 유지한다.")
    fun deletedNoteTrashEmptyTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]
        val noteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(noteSeq),
            deletedAt = DELETED_AT
        )
        noteCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteDeleteCommand
        )

        noteCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            deletedAt = DELETED_AT.plus(Duration.ofDays(1))
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findNoteRecipientDeletedAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "받은 사람이 처음 읽음 처리하면 마지막 수정 시각을 읽은 시각과 같은 UTC 시각으로 저장한다.")
    fun receivedNoteReadLastModifiedAtTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]

        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )

        assertEquals(STORED_READ_AT, findNoteLastModifiedAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "휴지통을 비우면 마지막 수정 시각을 삭제 시각과 같은 UTC 시각으로 저장한다.")
    fun trashEmptyLastModifiedAtTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]

        noteCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            deletedAt = DELETED_AT
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findNoteLastModifiedAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 그 사람이 보낸 휴지통 쪽지는 휴지통을 비워도 삭제하지 않는다.")
    fun blockedSenderTrashEmptyTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]
        val command = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        noteCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            deletedAt = DELETED_AT
        )

        assertNull(findNoteRecipientDeletedAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "휴지통으로 옮긴 지 30일이 된 쪽지는 휴지통을 비워도 삭제 시각을 저장하지 않는다.")
    fun expiredTrashNoteEmptyTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]
        val noteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = DELETED_AT.minus(Duration.ofDays(30))
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )

        noteCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            deletedAt = DELETED_AT
        )

        assertNull(findNoteRecipientDeletedAt(noteSeq = noteSeq))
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
        noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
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
            noteCommandService.saveNoteDraft(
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
            noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )

        val command = createDraftSaveCommand(draftId = DRAFT_ID)
        noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )

        val command = createDraftSaveCommand(draftId = DRAFT_ID)
        noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
            tlUser = user,
            command = draftSaveCommand.copy(fileIds = listOf(ownFileId))
        )
        noteCommandService.saveNoteDraft(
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

        noteCommandService.deleteNoteDraft(tlUser = user, draftId = DRAFT_ID)
        noteCommandService.deleteNoteDraft(tlUser = user, draftId = DRAFT_ID)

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
        noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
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
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = thirdDraftSaveCommand
        )

        noteCommandService.deleteNoteDraft(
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
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )

        noteCommandService.deleteNoteDraft(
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
                noteCommandService.saveNoteDraft(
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
    @DisplayName(value = "다른 친구에게 보낸 쪽지는 기존 임시 저장을 지우지 않는다.")
    fun unrelatedDraftSurvivesSendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서준"
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        val draftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = OTHER_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )
        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )

        assertEquals(OTHER_USER_SEQ, drafts.single().recipientUserSeq)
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
            noteCommandService.saveNoteDraft(tlUser = user, command = delayedSave)
        }
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = user,
            now = SAVED_AT
        )

        assertEquals(NOTE_ALREADY_SENT, exception.codeAndMessage)
        assertTrue(drafts.isEmpty())
    }

    @Test
    @DisplayName(value = "같은 친구에게 보내도 작성 중인 쪽지가 다르면 기존 임시 저장을 유지한다.")
    fun differentDraftForSameFriendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val draftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = SENT_AT.toInstant(UTC)
        )
        noteCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = draftSaveCommand
        )
        val command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
                .copy(draftId = "7cd31c1b-787d-4691-9d24-7764b9a39015")
        )
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SAVED_AT
        )

        assertEquals(CONTENT, drafts.single().contentHead)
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
            noteCommandService.saveNoteDraft(tlUser = user, command = command)
        }
        val stranger = assertThrows<CommonException> {
            noteCommandService.saveNoteDraft(tlUser = user, command = command.copy(recipientUserSeq = RECIPIENT_USER_SEQ))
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
                noteCommandService.saveNoteDraft(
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
                noteCommandService.saveNoteDraft(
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
                noteCommandService.saveNoteDraft(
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

    @Test
    @DisplayName(value = "받은 사람이 괴롭힘으로 신고하면 신고를 접수하고 신고한 시각을 저장한다.")
    fun receivedNoteReportTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]

        val command = createReportCommand(
            noteSeq = noteSeq,
            reasonCode = HARASSMENT,
            detail = null
        )
        noteCommandService.reportReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        val reports = findNoteReportRows()
        assertAll(
            { assertEquals(LocalDateTime.ofInstant(REPORTED_AT, UTC), findNoteReportedAt(noteSeq = noteSeq)) },
            { assertEquals(1, reports.size) },
            { assertEquals(noteSeq, reports[0]["note_seq"]) },
            { assertEquals(RECIPIENT_USER_SEQ, reports[0]["reporter_user_seq"]) },
            { assertEquals(RECEIVED.name, reports[0]["status"]) },
            { assertEquals(HARASSMENT.name, reports[0]["reason_code"]) },
            { assertEquals(null, reports[0]["detail"]) }
        )
    }

    @Test
    @DisplayName(value = "휴지통에 있는 쪽지를 기타 사유로 신고하면 신고 내용과 함께 접수한다.")
    fun trashNoteEtcReportTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]

        val command = createReportCommand(
            noteSeq = noteSeq,
            reasonCode = ETC,
            detail = "계속 연락해요"
        )
        noteCommandService.reportReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        val reports = findNoteReportRows()
        assertAll(
            { assertEquals(ETC.name, reports[0]["reason_code"]) },
            { assertEquals("계속 연락해요", reports[0]["detail"]) }
        )
    }

    @Test
    @DisplayName(value = "이미 신고한 쪽지를 다시 신고하면 NOTE_ALREADY_REPORTED 예외가 발생한다.")
    fun reportedNoteReReportRejectionTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]
        reportNote(noteSeq = noteSeq)

        val command = createReportCommand(
            noteSeq = noteSeq,
            reasonCode = HARASSMENT,
            detail = null
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.reportReceivedNote(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                command = command
            )
        }

        assertEquals(NOTE_ALREADY_REPORTED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 사람이 같은 쪽지를 동시에 두 번 신고하면 한 번만 접수한다.")
    fun concurrentNoteReportTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]
        val command = createReportCommand(
            noteSeq = noteSeq,
            reasonCode = HARASSMENT,
            detail = null
        )
        val tasks = (1..2).map {
            {
                noteCommandService.reportReceivedNote(
                    tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                    command = command
                )
            }
        }

        val results = ConcurrencyExecutor.run(tasks = tasks)

        val failure = results.single { it.isFailure }.exceptionOrNull()
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertEquals(NOTE_ALREADY_REPORTED, (failure as NoteTypeException).codeAndMessage) },
            { assertEquals(1, findNoteReportRows().size) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 자신이 보낸 쪽지를 신고하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun senderNoteReportRejectionTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]

        val command = createReportCommand(
            noteSeq = noteSeq,
            reasonCode = HARASSMENT,
            detail = null
        )
        val exception = assertThrows<NoteTypeException> {
            noteCommandService.reportReceivedNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertTrue(findNoteReportRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "신고한 쪽지를 열람하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun reportedNoteReadRejectionTest() {
        val noteSeq = insertReceivedNotes(count = 1)[0]
        reportNote(noteSeq = noteSeq)

        val exception = assertThrows<NoteTypeException> {
            noteCommandService.readReceivedNote(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = noteSeq,
                readAt = READ_AT
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 사람이 차단한 발신자의 쪽지는 신고할 수 없고 차단을 풀면 신고할 수 있다.")
    fun blockedSenderNoteReportTest() {
        val noteSeq = insertReceivedNotes(count = 1).single()
        val command = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        val exception = assertThrows<NoteTypeException> { reportNote(noteSeq = noteSeq) }

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(null, findNoteReportedAt(noteSeq = noteSeq)) },
            { assertTrue(findNoteReportRows().isEmpty()) }
        )

        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            blockedUserSeq = SENDER_USER_SEQ
        )
        reportNote(noteSeq = noteSeq)

        assertEquals(noteSeq, findNoteReportRows().single()["note_seq"])
    }

    @Test
    @DisplayName(value = "보낸 사람이 받은 사람을 차단했어도 받은 사람은 신고할 수 있다.")
    fun senderBlockedRecipientNoteReportTest() {
        val noteSeq = insertReceivedNotes(count = 1).single()
        val command = UserBlockCreateCommand(blockedUserSeq = RECIPIENT_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        reportNote(noteSeq = noteSeq)

        assertEquals(noteSeq, findNoteReportRows().single()["note_seq"])
    }

    @Test
    @DisplayName(value = "없는 쪽지와 영구 삭제한 쪽지는 신고할 수 없다.")
    fun missingOrDeletedNoteReportRejectionTest() {
        val deletedNoteSeq = insertTrashNotes(count = 1).single()
        val deletedNoteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(deletedNoteSeq),
            deletedAt = DELETED_AT
        )
        noteCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = deletedNoteDeleteCommand
        )

        listOf(MISSING_NOTE_SEQ, deletedNoteSeq).forEach { noteSeq ->
            val exception = assertThrows<NoteTypeException> { reportNote(noteSeq = noteSeq) }

            assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
        }
        assertTrue(findNoteReportRows().isEmpty())
    }

    @Test
    @DisplayName(value = "열람과 휴지통 이동이 신고와 동시에 실행되어도 신고 기록과 숨김 시각을 유지한다.")
    fun concurrentNoteReportReadAndTrashTest() {
        val noteSeq = insertReceivedNotes(count = 1).single()
        val recipient = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)
        val command = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT
        )
        val tasks = listOf<() -> Unit>(
            { reportNote(noteSeq = noteSeq) },
            {
                noteCommandService.readReceivedNote(
                    tlUser = recipient,
                    noteSeq = noteSeq,
                    readAt = READ_AT
                )
            },
            {
                noteCommandService.removeReceivedNotes(
                    tlUser = recipient,
                    command = command
                )
            }
        )

        val results = ConcurrencyExecutor.run(tasks = tasks)

        results.first().getOrThrow()
        results.drop(1).forEach { result ->
            result.onFailure { assertEquals(NOTE_NOT_FOUND, (it as NoteTypeException).codeAndMessage) }
        }
        assertAll(
            { assertEquals(noteSeq, findNoteReportRows().single()["note_seq"]) },
            { assertEquals(LocalDateTime.ofInstant(REPORTED_AT, UTC), findNoteReportedAt(noteSeq = noteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "신고가 반려되어도 휴지통에서 숨기고 휴지통 비우기 대상에서 제외한다.")
    fun dismissedReportTrashTest() {
        val (reportedNoteSeq, otherNoteSeq) = insertTrashNotes(count = 2)
        val recipient = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ)
        val dismissedNoteReport = NoteReportJpaEntity(
            noteSeq = reportedNoteSeq,
            reporterUserSeq = RECIPIENT_USER_SEQ,
            status = DISMISSED,
            reasonCode = HARASSMENT,
            detail = null
        )
        transactionTemplate.executeWithoutResult {
            noteCommandRepository.reportByNoteSeqAndRecipientUserSeq(
                noteSeq = reportedNoteSeq,
                recipientUserSeq = RECIPIENT_USER_SEQ,
                reportedAt = LocalDateTime.ofInstant(REPORTED_AT, UTC)
            )
            noteReportCommandRepository.save(noteReport = dismissedNoteReport)
        }

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val trash = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = recipient,
            cursor = cursor,
            now = DELETED_AT
        )
        noteCommandService.emptyTrash(
            tlUser = recipient,
            deletedAt = DELETED_AT
        )

        assertAll(
            { assertEquals(listOf(otherNoteSeq), trash.map { it.noteSeq }) },
            { assertEquals(null, findNoteRecipientDeletedAt(noteSeq = reportedNoteSeq)) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findNoteRecipientDeletedAt(noteSeq = otherNoteSeq)) },
            { assertEquals(LocalDateTime.ofInstant(REPORTED_AT, UTC), findNoteReportedAt(noteSeq = reportedNoteSeq)) }
        )
    }

    private fun reportNote(noteSeq: Long) {
        val command = createReportCommand(
            noteSeq = noteSeq,
            reasonCode = HARASSMENT,
            detail = null
        )
        noteCommandService.reportReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
    }

    private fun createReportCommand(
        noteSeq: Long,
        reasonCode: NoteReportReason,
        detail: String?
    ): NoteReportCommand {
        return NoteReportCommand(
            noteSeq = noteSeq,
            reasonCode = reasonCode,
            detail = detail,
            reportedAt = REPORTED_AT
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
            noteCommandService.saveNoteDraft(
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

    private fun insertReceivedNotes(count: Int): List<Long> {
        return (1..count).map {
            val noteCreateCommand = NoteGuestNoteCreateCommand(
                senderUserSeq = SENDER_USER_SEQ,
                recipientUserSeq = RECIPIENT_USER_SEQ,
                content = CONTENT,
                signature = SIGNATURE,
                sentAt = SENT_AT.toInstant(UTC)
            )
            noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        }
    }

    private fun insertTrashNotes(count: Int): List<Long> {
        val noteSeqs = insertReceivedNotes(count = count)
        val noteRemoveCommand = NoteRemoveCommand(
            noteSeqs = noteSeqs,
            trashedAt = TRASHED_AT
        )
        noteCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )
        return noteSeqs
    }
}
