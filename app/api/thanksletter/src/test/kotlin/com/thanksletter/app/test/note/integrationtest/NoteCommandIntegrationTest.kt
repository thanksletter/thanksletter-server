package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 쪽지 발송, 읽음 처리 통합 테스트")
internal class NoteCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
        private const val MISSING_NOTE_SEQ = 999L
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 12, 1, 12, 0)
        private val READ_AT: Instant = Instant.parse("2026-12-02T12:00:00.600Z")
        private val STORED_READ_AT: LocalDateTime = LocalDateTime.of(2026, 12, 2, 12, 0)
    }

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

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
        insertFriends(
            source = SENDER_USER_SEQ,
            target = RECIPIENT_USER_SEQ,
            deleted = false
        )

        val noteSeq = noteCommandService.sendNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
        )

        val notes = findNoteRows()
        assertAll(
            { assertEquals(1, notes.size) },
            { assertEquals(noteSeq, notes[0]["seq"]) },
            { assertEquals(SENDER_USER_SEQ, notes[0]["sender_user_seq"]) },
            { assertEquals(RECIPIENT_USER_SEQ, notes[0]["recipient_user_seq"]) },
            { assertEquals(CONTENT, notes[0]["content"]) },
            { assertEquals(SIGNATURE, notes[0]["signature"]) }
        )
    }

    @Test
    @DisplayName(value = "자기 자신에게 쪽지를 보내면 BAD_REQUEST 예외가 발생한다.")
    fun selfNoteRejectionTest() {
        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(recipientUserSeq = SENDER_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(BAD_REQUEST, exception.codeAndMessage) },
            { assertTrue(findNoteRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자에게 쪽지를 보내면 FORBIDDEN 예외가 발생한다.")
    fun notFriendNoteRejectionTest() {
        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(findNoteRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "친구를 삭제한 사용자에게 쪽지를 보내면 FORBIDDEN 예외가 발생한다.")
    fun deletedFriendNoteRejectionTest() {
        insertFriends(
            source = SENDER_USER_SEQ,
            target = RECIPIENT_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단해 친구 관계가 삭제되었으면 FORBIDDEN 예외가 발생한다.")
    fun blockedByRecipientNoteRejectionTest() {
        insertFriends(
            source = SENDER_USER_SEQ,
            target = RECIPIENT_USER_SEQ,
            deleted = true
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertTrue(findNoteRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 친구에게 쪽지를 보내면 FORBIDDEN 예외가 발생한다.")
    fun withdrawnFriendNoteRejectionTest() {
        insertFriends(
            source = SENDER_USER_SEQ,
            target = RECIPIENT_USER_SEQ,
            deleted = false
        )
        updateUserDeleted(userSeq = RECIPIENT_USER_SEQ)

        val exception = assertThrows<CommonException> {
            noteCommandService.sendNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = createSendCommand(recipientUserSeq = RECIPIENT_USER_SEQ)
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 사람이 12시 0분 0.6초에 처음 읽음 처리하면 읽은 시각을 12시 0분 0초로 저장한다.")
    fun receivedNoteFirstReadTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            createdAt = SENT_AT,
            readAt = null
        )

        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )

        assertEquals(STORED_READ_AT, findNoteReadAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "이미 읽은 쪽지를 1시간 뒤 다시 읽음 처리하면 처음 읽은 시각을 유지한다.")
    fun receivedNoteReReadTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            createdAt = SENT_AT,
            readAt = STORED_READ_AT
        )

        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT.plus(Duration.ofHours(1))
        )

        assertEquals(STORED_READ_AT, findNoteReadAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "보낸 사람이 읽음 처리하면 NOTE_NOT_FOUND 예외가 발생하고 읽은 시각을 저장하지 않는다.")
    fun senderReceivedNoteReadRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            createdAt = SENT_AT,
            readAt = null
        )

        val exception = assertThrows<NoteTypeException> {
            noteCommandService.readReceivedNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                noteSeq = noteSeq,
                readAt = READ_AT
            )
        }

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertNull(findNoteReadAt(noteSeq = noteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 그 사람이 보낸 쪽지를 읽음 처리할 때 NOTE_NOT_FOUND 예외가 발생하고 읽은 시각을 저장하지 않는다.")
    fun blockedSenderNoteReadRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )

        val exception = assertThrows<NoteTypeException> {
            noteCommandService.readReceivedNote(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = noteSeq,
                readAt = READ_AT
            )
        }

        assertAll(
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertNull(findNoteReadAt(noteSeq = noteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람의 차단을 해제했으면 그 사람이 보낸 쪽지를 다시 읽음 처리할 수 있다.")
    fun unblockedSenderNoteReadTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = CONTENT,
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )
        updateUserBlockDeleted()

        noteCommandService.readReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            readAt = READ_AT
        )

        assertEquals(STORED_READ_AT, findNoteReadAt(noteSeq = noteSeq))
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

    private fun createSendCommand(recipientUserSeq: Long): NoteSendCommand {
        return NoteSendCommand(
            recipientUserSeq = recipientUserSeq,
            content = CONTENT,
            signature = SIGNATURE
        )
    }
}
