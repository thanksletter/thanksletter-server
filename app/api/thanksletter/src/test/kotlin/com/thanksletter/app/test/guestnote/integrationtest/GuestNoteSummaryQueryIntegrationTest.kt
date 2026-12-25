package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteSentSummaryDto
import com.thanksletter.domain.note.NotePreview.CONTENT_HEAD_MAX_LENGTH
import com.thanksletter.modules.api.paging.Cursor
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 링크로 보낸 쪽지 목록 조회 통합 테스트")
internal class GuestNoteSummaryQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val CONTENT = "늘 도와줘서 고마워"
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val VIEWED_AT: Instant = SENT_AT.plusSeconds(3_600)
    }

    @Autowired
    private lateinit var guestNoteQueryService: GuestNoteQueryUseCase

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(userSeq = SENDER_USER_SEQ, nickname = "지민")
        insertUserSocialAccount(userSeq = OTHER_USER_SEQ, nickname = "민서")
    }

    @Test
    @DisplayName(value = "링크로 보낸 쪽지 목록을 조회하면 링크 토큰, 본문 앞부분, 보낸 시각, 만료 시각을 최근에 보낸 순서로 응답한다.")
    fun sentGuestNoteSummariesTest() {
        val first = sendGuestNote()
        val second = sendGuestNote(
            content = "가".repeat(CONTENT_HEAD_MAX_LENGTH + 1),
            password = "pass1234"
        )
        val createdAt = LocalDateTime.of(2026, 12, 19, 12, 0)
        updateGuestNoteCreatedAt(guestNoteSeq = first.guestNoteSeq, createdAt = createdAt)

        val guestNotes = findSentGuestNotes()

        assertAll(
            { assertEquals(listOf(second.guestNoteSeq, first.guestNoteSeq), guestNotes.map { it.guestNoteSeq }) },
            { assertEquals("가".repeat(CONTENT_HEAD_MAX_LENGTH), guestNotes[0].contentHead) },
            { assertEquals(first.linkToken, guestNotes[1].linkToken) },
            { assertEquals(CONTENT, guestNotes[1].contentHead) },
            { assertEquals(createdAt, guestNotes[1].sentAt) },
            { assertEquals(first.expiresAt, guestNotes[1].expiresAt.toInstant(UTC)) }
        )
    }

    @Test
    @DisplayName(value = "마지막으로 조회한 쪽지를 커서로 전달하면 그보다 먼저 보낸 쪽지를 조회 개수만큼 응답한다.")
    fun sentGuestNoteSummariesCursorTest() {
        sendGuestNote()
        val second = sendGuestNote()
        val third = sendGuestNote()

        val guestNotes = findSentGuestNotes(index = third.guestNoteSeq, limit = 1)

        assertEquals(listOf(second.guestNoteSeq), guestNotes.map { it.guestNoteSeq })
    }

    @Test
    @DisplayName(value = "다른 사용자가 링크로 보낸 쪽지는 응답하지 않는다.")
    fun otherSenderGuestNoteExclusionTest() {
        sendGuestNote(senderUserSeq = OTHER_USER_SEQ)

        assertEquals(emptyList<GuestNoteSentSummaryDto>(), findSentGuestNotes())
    }

    @Test
    @DisplayName(value = "받은 사람이 답장하기를 누른 쪽지는 응답하지 않는다.")
    fun acceptedGuestNoteExclusionTest() {
        val sent = sendGuestNote()
        val command = GuestNoteAcceptCommand(
            linkToken = sent.linkToken,
            password = null,
            acceptedAt = VIEWED_AT
        )
        guestNoteFacade.acceptGuestNote(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = command
        )

        assertEquals(emptyList<GuestNoteSentSummaryDto>(), findSentGuestNotes())
    }

    @Test
    @DisplayName(value = "만료 시각 1초 전에는 쪽지를 응답하고 만료 시각이 되면 응답하지 않는다.")
    fun expiredGuestNoteExclusionTest() {
        val sent = sendGuestNote()

        assertAll(
            { assertEquals(1, findSentGuestNotes(now = sent.expiresAt.minusSeconds(1)).size) },
            { assertEquals(0, findSentGuestNotes(now = sent.expiresAt).size) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 쪽지는 응답하지 않는다.")
    fun deletedGuestNoteExclusionTest() {
        val sent = sendGuestNote()
        guestNoteCommandService.deleteSentGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            guestNoteSeq = sent.guestNoteSeq
        )

        assertEquals(emptyList<GuestNoteSentSummaryDto>(), findSentGuestNotes())
    }

    private fun findSentGuestNotes(
        index: Long? = null,
        limit: Int = 20,
        now: Instant = VIEWED_AT
    ): List<GuestNoteSentSummaryDto> {
        return guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(index = index, limit = limit),
            now = now
        )
    }

    private fun sendGuestNote(
        senderUserSeq: Long = SENDER_USER_SEQ,
        content: String = CONTENT,
        password: String? = null
    ): GuestNoteSendResultDto {
        val command = GuestNoteSendCommand(
            content = content,
            signature = "지민",
            password = password,
            fileIds = emptyList(),
            sentAt = SENT_AT
        )
        return guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = senderUserSeq),
            command = command
        )
    }
}
