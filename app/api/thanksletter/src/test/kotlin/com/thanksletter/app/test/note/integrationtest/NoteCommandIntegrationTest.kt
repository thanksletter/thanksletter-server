package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 쪽지 발송 통합 테스트")
internal class NoteCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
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

    private fun createSendCommand(recipientUserSeq: Long): NoteSendCommand {
        return NoteSendCommand(
            recipientUserSeq = recipientUserSeq,
            content = CONTENT,
            signature = SIGNATURE
        )
    }
}
