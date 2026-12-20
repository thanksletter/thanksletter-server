package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.note.facade.NoteRetentionFacade
import com.thanksletter.app.core.note.facade.NoteRetentionFacade.Companion.BATCH_SIZE
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy.LINK_VALID_DURATION
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.image.ImageType.NOTE
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 만료된 비회원 쪽지 정리 통합 테스트")
internal class GuestNoteRetentionFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private val NOW: Instant = Instant.parse("2026-12-19T19:00:00Z")
        private val NOW_DATE_TIME: LocalDateTime = LocalDateTime.ofInstant(NOW, UTC)
    }

    @Autowired
    private lateinit var noteRetentionFacade: NoteRetentionFacade

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    private var tokenNumber = 0

    @BeforeEach
    fun setUp() {
        tokenNumber = 0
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
    @DisplayName(value = "수락 전이고 만료 시각이 현재인 비회원 쪽지는 사진과 함께 삭제하고 1초 뒤 만료되는 비회원 쪽지는 남긴다.")
    fun expiredUnacceptedGuestNoteDeleteTest() {
        val expiredSeq = insertGuestNote(expiresAt = NOW_DATE_TIME)
        val remainingSeq = insertGuestNote(expiresAt = NOW_DATE_TIME.plusSeconds(1))
        insertImage(
            imageType = GUEST_NOTE.name,
            targetSeq = expiredSeq,
            fileId = "0193a1b2-c3d4-7e5f-8a6b-000000000101"
        )
        insertImage(
            imageType = GUEST_NOTE.name,
            targetSeq = remainingSeq,
            fileId = "0193a1b2-c3d4-7e5f-8a6b-000000000102"
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(1, result.unacceptedGuestNoteCount) },
            { assertEquals(0, result.acceptedGuestNoteCount) },
            { assertEquals(listOf(remainingSeq), findGuestNoteRows().map { it["seq"] }) },
            { assertEquals(listOf(remainingSeq), findImageRows().map { it["target_seq"] }) }
        )
    }

    @Test
    @DisplayName(value = "수락 전 비회원 쪽지가 한 번에 처리하는 양보다 1개 많아도 만료된 쪽지를 모두 삭제한다.")
    fun expiredUnacceptedGuestNotesOverBatchSizeDeleteTest() {
        (0..BATCH_SIZE).forEach { insertGuestNote(expiresAt = NOW_DATE_TIME.minusDays(1)) }

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(BATCH_SIZE + 1, result.unacceptedGuestNoteCount) },
            { assertTrue(findGuestNoteRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "수락한 만료 비회원 쪽지는 비회원 쪽지만 삭제하고 받은 쪽지와 쪽지 사진은 그대로 둔다.")
    fun expiredAcceptedGuestNoteDeleteTest() {
        val guestNoteSeq = insertGuestNote(expiresAt = NOW_DATE_TIME.minusSeconds(1))
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "이관한 쪽지",
            createdAt = NOW_DATE_TIME.minusDays(20),
            readAt = null
        )
        markAccepted(
            guestNoteSeq = guestNoteSeq,
            noteSeq = noteSeq
        )
        insertImage(
            imageType = NOTE.name,
            targetSeq = noteSeq,
            fileId = "0193a1b2-c3d4-7e5f-8a6b-000000000103"
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(1, result.acceptedGuestNoteCount) },
            { assertEquals(0, result.unacceptedGuestNoteCount) },
            { assertTrue(findGuestNoteRows().isEmpty()) },
            { assertEquals(listOf(noteSeq), findNoteRows().map { it["seq"] }) },
            { assertEquals(listOf(noteSeq), findImageRows().map { it["target_seq"] }) }
        )
    }

    @Test
    @DisplayName(value = "수락한 비회원 쪽지가 아직 만료되지 않았으면 삭제하지 않는다.")
    fun notExpiredAcceptedGuestNoteKeepTest() {
        val guestNoteSeq = insertGuestNote(expiresAt = NOW_DATE_TIME.plusSeconds(1))
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "이관한 쪽지",
            createdAt = NOW_DATE_TIME.minusDays(20),
            readAt = null
        )
        markAccepted(
            guestNoteSeq = guestNoteSeq,
            noteSeq = noteSeq
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(0, result.acceptedGuestNoteCount) },
            { assertEquals(listOf(guestNoteSeq), findGuestNoteRows().map { it["seq"] }) }
        )
    }

    @Test
    @DisplayName(value = "만료되어 삭제된 비회원 쪽지를 같은 임시 저장 식별자로 다시 요청하면 새 링크와 새 만료 시각으로 저장한다.")
    fun deletedGuestNoteSendRetryTest() {
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val command = GuestNoteSendCommand(
            content = "고마워",
            signature = "지민",
            password = "pass1234",
            fileIds = emptyList(),
            sentAt = NOW.minus(LINK_VALID_DURATION),
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337"
        )
        val deleted = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command
        )
        noteRetentionFacade.deleteExpiredNotes(now = NOW)

        val result = guestNoteFacade.sendGuestNote(
            tlUser = user,
            command = command.copy(sentAt = NOW)
        )

        assertAll(
            { assertNotEquals(deleted.linkToken, result.linkToken) },
            { assertEquals(NOW.plus(LINK_VALID_DURATION), result.expiresAt) },
            { assertEquals(listOf(result.guestNoteSeq), findGuestNoteRows().map { it["seq"] }) }
        )
    }

    private fun insertGuestNote(expiresAt: LocalDateTime): Long {
        tokenNumber += 1
        jdbcTemplate.update(
            "INSERT INTO guest_note (sender_user_seq, content, signature, password_hash, link_token, expires_at) VALUES (?, '본문', '지민', 'hash', ?, ?)",
            SENDER_USER_SEQ,
            tokenNumber.toString().padStart(32, 'a'),
            Timestamp.valueOf(expiresAt)
        )
        return jdbcTemplate.queryForObject(
            "SELECT MAX(seq) FROM guest_note",
            Long::class.java
        )!!
    }

    private fun markAccepted(
        guestNoteSeq: Long,
        noteSeq: Long
    ) {
        jdbcTemplate.update(
            "UPDATE guest_note SET accepted_user_seq = ?, accepted_note_seq = ?, accepted_at = ? WHERE seq = ?",
            RECIPIENT_USER_SEQ,
            noteSeq,
            Timestamp.valueOf(NOW_DATE_TIME.minusDays(10)),
            guestNoteSeq
        )
    }
}
