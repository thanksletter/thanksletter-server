package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.LINK_TOKEN_LENGTH
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.crypto.password.PasswordEncoder

@DisplayName(value = "[IntegrationTest] 비회원 쪽지 작성 통합 테스트")
internal class GuestNoteCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
        private const val PASSWORD = "pass1234"
        private val TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{$LINK_TOKEN_LENGTH}$")
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00.789Z")
    }

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

    @Autowired
    private lateinit var passwordEncoder: PasswordEncoder

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = SENDER_USER_SEQ,
            nickname = "지민"
        )
    }

    @Test
    @DisplayName(value = "비회원 쪽지를 보내면 보낸 사람, 본문, 서명을 저장하고 식별자와 링크 토큰을 응답한다.")
    fun guestNoteSendSaveTest() {
        val result = sendGuestNote()

        val rows = findGuestNoteRows()
        assertAll(
            { assertEquals(1, rows.size) },
            { assertEquals(result.guestNoteSeq, rows[0]["seq"]) },
            { assertEquals(SENDER_USER_SEQ, rows[0]["sender_user_seq"]) },
            { assertEquals(CONTENT, rows[0]["content"]) },
            { assertEquals(SIGNATURE, rows[0]["signature"]) },
            { assertEquals(result.linkToken, rows[0]["link_token"]) }
        )
    }

    @Test
    @DisplayName(value = "비회원 쪽지를 보내면 비밀번호는 BCrypt 해시로만 저장한다.")
    fun guestNotePasswordHashTest() {
        sendGuestNote()

        val passwordHash = findGuestNoteRows()[0]["password_hash"] as String
        assertAll(
            { assertNotEquals(PASSWORD, passwordHash) },
            { assertTrue(passwordHash.startsWith("\$2")) },
            { assertTrue(passwordEncoder.matches(PASSWORD, passwordHash)) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호 없이 비회원 쪽지를 보내면 비밀번호 해시를 null로 저장한다.")
    fun guestNoteWithoutPasswordSendTest() {
        guestNoteCommandService.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = GuestNoteSendCommand(
                content = CONTENT,
                signature = SIGNATURE,
                password = null,
                fileIds = emptyList(),
                sentAt = SENT_AT
            )
        )

        assertNull(findGuestNoteRows().single()["password_hash"])
    }

    @Test
    @DisplayName(value = "비회원 쪽지를 보내면 영문과 숫자 32자 링크 토큰을 저장한다.")
    fun guestNoteLinkTokenTest() {
        val result = sendGuestNote()

        assertTrue(TOKEN_PATTERN.matches(input = result.linkToken))
    }

    @Test
    @DisplayName(value = "비회원 쪽지를 보내면 보낸 시각에서 30일 뒤를 초 단위로 만료 시각에 저장한다.")
    fun guestNoteExpiresAtTest() {
        val result = sendGuestNote()

        val expectedExpiresAt = GuestNoteLinkPolicy.calculateExpiresAt(now = SENT_AT).epochSecond
        val savedExpiresAt = findGuestNoteRows()[0]["expires_at"] as LocalDateTime
        assertAll(
            { assertEquals(expectedExpiresAt, savedExpiresAt.toEpochSecond(UTC)) },
            { assertEquals(expectedExpiresAt, result.expiresAt.epochSecond) },
            { assertEquals(0, result.expiresAt.nano) }
        )
    }

    @Test
    @DisplayName(value = "비회원 쪽지를 두 번 보내면 서로 다른 링크 토큰을 저장한다.")
    fun guestNoteLinkTokenUniqueTest() {
        val first = sendGuestNote()
        val second = sendGuestNote()

        assertNotEquals(first.linkToken, second.linkToken)
    }

    private fun sendGuestNote(): GuestNoteSendResultDto {
        val result = guestNoteCommandService.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = GuestNoteSendCommand(
                content = CONTENT,
                signature = SIGNATURE,
                password = PASSWORD,
                fileIds = emptyList(),
                sentAt = SENT_AT
            )
        )
        return result
    }
}
