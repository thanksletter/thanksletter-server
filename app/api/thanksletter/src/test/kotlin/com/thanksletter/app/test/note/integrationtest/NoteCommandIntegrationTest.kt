package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_REPORTED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.note.NoteReportReason
import com.thanksletter.domain.note.NoteReportReason.ETC
import com.thanksletter.domain.note.NoteReportReason.HARASSMENT
import com.thanksletter.domain.note.NoteReportStatus.RECEIVED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 쪽지 발송, 읽음 처리, 신고 통합 테스트")
internal class NoteCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
        private const val MISSING_NOTE_SEQ = 999L
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 12, 1, 12, 0)
        private val READ_AT: Instant = Instant.parse("2026-12-02T12:00:00.600Z")
        private val STORED_READ_AT: LocalDateTime = LocalDateTime.of(2026, 12, 2, 12, 0)
        private val TRASHED_AT: Instant = Instant.parse("2026-12-03T12:00:00.600Z")
        private val DELETED_AT: Instant = Instant.parse("2026-12-04T12:00:00Z")
        private val SAVED_AT: Instant = Instant.parse("2026-12-05T12:00:00Z")
        private val REPORTED_AT: Instant = Instant.parse("2026-12-06T12:00:00Z")
    }

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteDraftCommandService: NoteDraftCommandUseCase

    @Autowired
    private lateinit var noteTrashCommandService: NoteTrashCommandUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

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
        noteDraftCommandService.saveNoteDraft(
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
        noteDraftCommandService.saveNoteDraft(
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
    @DisplayName(value = "영구 삭제한 쪽지를 열람하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun deletedNoteReadRejectionTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]
        val noteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(noteSeq),
            deletedAt = DELETED_AT
        )
        noteTrashCommandService.deleteTrashNotes(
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
        noteDraftCommandService.saveNoteDraft(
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
        noteDraftCommandService.saveNoteDraft(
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
        noteTrashCommandService.deleteTrashNotes(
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
                noteTrashCommandService.removeReceivedNotes(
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
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )
        return noteSeqs
    }
}
