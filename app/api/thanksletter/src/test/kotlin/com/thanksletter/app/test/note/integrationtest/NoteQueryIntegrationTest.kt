package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.note.NotePreview.CONTENT_HEAD_MAX_LENGTH
import com.thanksletter.domain.note.NoteRetention.TRASH_PERIOD
import com.thanksletter.modules.api.paging.Cursor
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

@DisplayName(value = "[IntegrationTest] 받은 쪽지, 보낸 쪽지, 휴지통 목록, 상세, 임시 저장 조회 통합 테스트")
internal class NoteQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val OTHER_DRAFT_ID = "7cd31c1b-787d-4691-9d24-7764b9a39015"
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val SENDER_NICKNAME = "지민"
        private const val MISSING_NOTE_SEQ = 999L
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 12, 1, 12, 0)
        private val NOW: Instant = Instant.parse("2026-12-10T00:00:00Z")
    }

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var noteSummaryQueryRepository: NoteSummaryQueryRepository

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = SENDER_USER_SEQ,
            nickname = SENDER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = RECIPIENT_USER_SEQ,
            nickname = "민서"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "서준"
        )
    }

    @Test
    @DisplayName(value = "받은 쪽지만 최근에 받은 순서로 조회한다.")
    fun receivedNoteSummariesTest() {
        val firstNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "첫 번째",
            createdAt = SENT_AT,
            readAt = SENT_AT.plusHours(1)
        )
        insertNote(
            senderUserSeq = RECIPIENT_USER_SEQ,
            recipientUserSeq = OTHER_USER_SEQ,
            content = "내가 보낸 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        val secondNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "두 번째",
            createdAt = SENT_AT.plusDays(1),
            readAt = null
        )

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(listOf(secondNoteSeq, firstNoteSeq), notes.map { it.noteSeq }) },
            { assertEquals(SENDER_NICKNAME, notes[0].senderNickname) },
            { assertEquals(SENT_AT.plusDays(1), notes[0].receivedAt) },
            { assertNull(notes[0].readAt) },
            { assertEquals(SENT_AT.plusHours(1), notes[1].readAt) }
        )
    }

    @Test
    @DisplayName(value = "받은 쪽지 목록에 표시되는 안 읽은 쪽지만 개수에 포함한다.")
    fun unreadReceivedNoteCountTest() {
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "안 읽은 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "읽은 쪽지",
            createdAt = SENT_AT,
            readAt = SENT_AT.plusHours(1)
        )
        val trashedNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "휴지통 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = trashedNoteSeq,
            trashedAt = SENT_AT.plusDays(1)
        )
        insertNote(
            senderUserSeq = OTHER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "차단한 사람이 보낸 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = OTHER_USER_SEQ
        )

        val unreadCount = noteQueryService.countUnreadReceivedNotes(tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ))

        assertEquals(1L, unreadCount)
    }

    @Test
    @DisplayName(value = "사진을 첨부한 받은 쪽지는 사진이 있다고 조회한다.")
    fun photoNoteSummaryTest() {
        val photoNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "사진",
            createdAt = SENT_AT,
            readAt = null
        )
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "글만",
            createdAt = SENT_AT,
            readAt = null
        )
        insertImage(
            imageType = NOTE.name,
            targetSeq = photoNoteSeq,
            fileId = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        )

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(mapOf(photoNoteSeq to true), notes.filter { it.hasPhoto }.associate { it.noteSeq to it.hasPhoto })
        assertEquals(1, notes.count { !it.hasPhoto })
    }

    @Test
    @DisplayName(value = "이전 응답의 마지막 쪽지 식별자를 index로 주면 그보다 먼저 받은 쪽지를 limit 개수만큼 조회한다.")
    fun receivedNoteSummariesNextPageTest() {
        val noteSeqs = (1..3).map {
            insertNote(
                senderUserSeq = SENDER_USER_SEQ,
                recipientUserSeq = RECIPIENT_USER_SEQ,
                content = "쪽지 $it",
                createdAt = SENT_AT.plusMinutes(it.toLong()),
                readAt = null
            )
        }

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = noteSeqs[2],
                limit = 1
            )
        )

        assertEquals(listOf(noteSeqs[1]), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "보낸 사람이 탈퇴했으면 보낸 사람 이름 없이 조회한다.")
    fun withdrawnSenderNoteSummaryTest() {
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        updateUserDeleted(userSeq = SENDER_USER_SEQ)

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(1, notes.size) },
            { assertNull(notes[0].senderNickname) }
        )
    }

    @Test
    @DisplayName(value = "휴지통으로 옮긴 쪽지는 받은 쪽지 목록에서 제외한다.")
    fun trashedNoteExcludedFromReceivedNoteSummariesTest() {
        val trashedNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "휴지통",
            createdAt = SENT_AT,
            readAt = null
        )
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "받은 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = trashedNoteSeq,
            trashedAt = SENT_AT.plusDays(1)
        )

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(noteSeq), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "상세 조회 쿼리는 신고한 쪽지를 반환하지 않는다.")
    fun reportedNoteDetailQueryTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "신고 대상",
            createdAt = SENT_AT,
            readAt = null
        )

        fun findDetail() = noteSummaryQueryRepository.findReceivedDetailByNoteSeqAndRecipientUserSeq(
            noteSeq = noteSeq,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            trashedAfter = SENT_AT
        )

        assertEquals(noteSeq, findDetail()?.noteSeq)
        updateNoteReportedAt(
            noteSeq = noteSeq,
            reportedAt = SENT_AT.plusDays(1)
        )

        assertNull(findDetail())
    }

    @Test
    @DisplayName(value = "받은 사람이 신고한 쪽지는 받은 쪽지 목록에서 제외하고 보낸 쪽지 목록에서는 조회한다.")
    fun reportedNoteSummariesTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "신고",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteReportedAt(
            noteSeq = noteSeq,
            reportedAt = SENT_AT.plusDays(1)
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )

        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(emptyList<Long>(), receivedNotes.map { it.noteSeq }) },
            { assertEquals(listOf(noteSeq), sentNotes.map { it.noteSeq }) }
        )
    }

    @Test
    @DisplayName(value = "보낸 쪽지만 최근에 보낸 순서로 받은 사람의 읽은 시각과 함께 조회한다.")
    fun sentNoteSummariesTest() {
        val readNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "읽은 쪽지",
            createdAt = SENT_AT,
            readAt = SENT_AT.plusHours(1)
        )
        insertNote(
            senderUserSeq = OTHER_USER_SEQ,
            recipientUserSeq = SENDER_USER_SEQ,
            content = "내가 받은 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        val unreadNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = OTHER_USER_SEQ,
            content = "읽지 않은 쪽지",
            createdAt = SENT_AT.plusDays(1),
            readAt = null
        )

        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(listOf(unreadNoteSeq, readNoteSeq), notes.map { it.noteSeq }) },
            { assertEquals("서준", notes[0].recipientNickname) },
            { assertEquals(SENT_AT.plusDays(1), notes[0].sentAt) },
            { assertNull(notes[0].readAt) },
            { assertEquals(SENT_AT.plusHours(1), notes[1].readAt) }
        )
    }

    @Test
    @DisplayName(value = "받은 사람이 휴지통으로 옮긴 쪽지도 보낸 쪽지 목록에서 조회한다.")
    fun trashedNoteIncludedInSentNoteSummariesTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "휴지통",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = noteSeq,
            trashedAt = SENT_AT.plusDays(1)
        )

        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(noteSeq), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "받은 사람이 탈퇴했으면 받은 사람 이름 없이 보낸 쪽지를 조회한다.")
    fun withdrawnRecipientSentNoteSummaryTest() {
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        updateUserDeleted(userSeq = RECIPIENT_USER_SEQ)

        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertAll(
            { assertEquals(1, notes.size) },
            { assertNull(notes[0].recipientNickname) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 받은 사람을 차단했으면 그 사람에게 보낸 쪽지는 보낸 쪽지 목록에서 조회하지 않는다.")
    fun blockedRecipientSentNoteSummariesTest() {
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = SENDER_USER_SEQ,
            blockedUserSeq = RECIPIENT_USER_SEQ
        )

        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(emptyList<Long>(), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "보낸 사람이 받은 사람의 차단을 해제했으면 그 사람에게 보낸 쪽지를 보낸 쪽지 목록에서 다시 조회한다.")
    fun unblockedRecipientSentNoteSummariesTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = SENDER_USER_SEQ,
            blockedUserSeq = RECIPIENT_USER_SEQ
        )
        updateUserBlockDeleted()

        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(noteSeq), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "받은 사람이 보낸 사람을 차단했으면 보낸 사람은 보낸 쪽지를 그대로 조회한다.")
    fun recipientBlockedSenderSentNoteSummariesTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )

        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(noteSeq), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "휴지통 목록은 내가 받아서 휴지통으로 옮긴 쪽지만 옮긴 시각과 함께 조회한다.")
    fun trashNoteSummariesTest() {
        val trashedAt = SENT_AT.plusDays(1)
        val olderTrashedNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "이전 휴지통 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        val trashedNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "휴지통",
            createdAt = SENT_AT,
            readAt = null
        )
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "받은 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        val otherTrashedNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = OTHER_USER_SEQ,
            content = "다른 사람 휴지통",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = olderTrashedNoteSeq,
            trashedAt = trashedAt
        )
        updateNoteRecipientTrashedAt(
            noteSeq = trashedNoteSeq,
            trashedAt = trashedAt
        )
        updateNoteRecipientTrashedAt(
            noteSeq = otherTrashedNoteSeq,
            trashedAt = trashedAt
        )

        val notes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 1
            ),
            now = NOW
        )

        assertAll(
            { assertEquals(listOf(trashedNoteSeq), notes.map { it.noteSeq }) },
            {
                assertEquals(
                    2L,
                    noteQueryService.countTrashNotes(
                        tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                        now = NOW
                    )
                )
            },
            { assertEquals(trashedAt, notes[0].trashedAt) },
            { assertEquals(SENDER_NICKNAME, notes[0].senderNickname) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 그 사람이 보낸 쪽지는 휴지통 목록에서도 조회하지 않는다.")
    fun blockedSenderTrashNoteSummariesTest() {
        val trashedAt = SENT_AT.plusDays(1)
        val blockedNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "차단한 사람이 보낸 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        val otherNoteSeq = insertNote(
            senderUserSeq = OTHER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "다른 친구가 보낸 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = blockedNoteSeq,
            trashedAt = trashedAt
        )
        updateNoteRecipientTrashedAt(
            noteSeq = otherNoteSeq,
            trashedAt = trashedAt
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )

        val notes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            ),
            now = NOW
        )

        assertEquals(listOf(otherNoteSeq), notes.map { it.noteSeq })
        assertEquals(1L, noteQueryService.countTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            now = NOW
        ))
    }

    @Test
    @DisplayName(value = "휴지통으로 옮긴 지 30일이 된 쪽지는 조회하지 않고 29일이 된 쪽지는 조회한다.")
    fun expiredTrashNoteSummariesTest() {
        val expiredNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "30일 된 쪽지",
            createdAt = SENT_AT.minusDays(40),
            readAt = null
        )
        val trashNoteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "29일 된 쪽지",
            createdAt = SENT_AT.minusDays(40),
            readAt = null
        )
        val now = LocalDateTime.ofInstant(NOW, UTC)
        updateNoteRecipientTrashedAt(
            noteSeq = expiredNoteSeq,
            trashedAt = now.minusDays(30)
        )
        updateNoteRecipientTrashedAt(
            noteSeq = trashNoteSeq,
            trashedAt = now.minusDays(29)
        )

        val notes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            ),
            now = NOW
        )

        assertEquals(listOf(trashNoteSeq), notes.map { it.noteSeq })
        assertEquals(1L, noteQueryService.countTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            now = NOW
        ))
    }

    @Test
    @DisplayName(value = "받은 사람이 영구 삭제한 쪽지는 휴지통 목록에서 제외하고 보낸 쪽지 목록에서는 조회한다.")
    fun deletedNoteSummariesTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "영구 삭제",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = noteSeq,
            trashedAt = SENT_AT.plusDays(1)
        )
        updateNoteRecipientDeletedAt(
            noteSeq = noteSeq,
            deletedAt = SENT_AT.plusDays(2)
        )
        val cursor = Cursor(
            index = null,
            limit = 20
        )

        val trashNotes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor,
            now = NOW
        )
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(emptyList<Long>(), trashNotes.map { it.noteSeq }) },
            {
                assertEquals(
                    0L,
                    noteQueryService.countTrashNotes(
                        tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                        now = NOW
                    )
                )
            },
            { assertEquals(listOf(noteSeq), sentNotes.map { it.noteSeq }) }
        )
    }

    @Test
    @DisplayName(value = "본문이 이모지 201자이면 본문 앞 200자만 조회한다.")
    fun receivedNoteContentHeadTest() {
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "😀".repeat(n = CONTENT_HEAD_MAX_LENGTH + 1),
            createdAt = SENT_AT,
            readAt = null
        )

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals("😀".repeat(n = CONTENT_HEAD_MAX_LENGTH), notes[0].contentHead)
    }

    @Test
    @DisplayName(value = "임시 저장한 쪽지를 받는 사람 이름과 함께 조회한다.")
    fun noteDraftTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "작성 중",
            savedAt = SENT_AT
        )
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = null,
            content = "다른 쪽지",
            savedAt = SENT_AT,
            draftId = OTHER_DRAFT_ID
        )
        insertNoteDraft(
            userSeq = OTHER_USER_SEQ,
            recipientUserSeq = null,
            content = "다른 사람이 작성 중",
            savedAt = SENT_AT
        )

        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = SENT_AT.toInstant(UTC)
        )

        assertAll(
            { assertEquals(DRAFT_ID, draft.draftId) },
            { assertEquals(RECIPIENT_USER_SEQ, draft.recipientUserSeq) },
            { assertEquals("민서", draft.recipientNickname) },
            { assertEquals("작성 중", draft.content) },
            { assertEquals("지민", draft.signature) },
            { assertEquals(SENT_AT, draft.savedAt) }
        )
    }

    @Test
    @DisplayName(value = "친구 관계가 끝나면 받는 사람의 번호와 이름 없이 본문만 이어 쓸 수 있다.")
    fun formerFriendDraftTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = true)
        assertHiddenDraftRecipient()
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자 번호가 저장되어 있어도 닉네임이 노출되지 않는다.")
    fun strangerDraftTest() {
        assertHiddenDraftRecipient()
    }

    @Test
    @DisplayName(value = "내가 차단한 친구는 임시 저장한 쪽지의 받는 사람에서 제외한다.")
    fun blockedDraftRecipientTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        insertUserBlock(blockerUserSeq = SENDER_USER_SEQ, blockedUserSeq = RECIPIENT_USER_SEQ)
        assertHiddenDraftRecipient()
    }

    private fun assertHiddenDraftRecipient() {
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "작성 중",
            savedAt = SENT_AT
        )

        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = SENT_AT.toInstant(UTC)
        )

        assertEquals("작성 중", draft.content)
        assertNull(draft.recipientUserSeq)
        assertNull(draft.recipientNickname)
    }

    @Test
    @DisplayName(value = "나를 차단한 친구는 받는 사람으로 유지하고 저장한 지 90일이 되면 쪽지를 찾을 수 없다.")
    fun draftExpirationTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        insertUserBlock(blockerUserSeq = RECIPIENT_USER_SEQ, blockedUserSeq = SENDER_USER_SEQ)
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "작성 중",
            savedAt = SENT_AT
        )
        val user = createThanksLetterUser(userSeq = SENDER_USER_SEQ)
        val expiresAt = SENT_AT.plusDays(90).toInstant(UTC)

        val draft = noteQueryService.findNoteDraftByDraftId(tlUser = user, draftId = DRAFT_ID, now = expiresAt.minusSeconds(1))

        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findNoteDraftByDraftId(tlUser = user, draftId = DRAFT_ID, now = expiresAt)
        }
        assertEquals(RECIPIENT_USER_SEQ, draft.recipientUserSeq)
        assertEquals(NOTE_DRAFT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "임시 저장이 없으면 NOTE_DRAFT_NOT_FOUND 예외가 발생한다.")
    fun missingNoteDraftTest() {
        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findNoteDraftByDraftId(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                draftId = DRAFT_ID,
                now = SENT_AT.toInstant(UTC)
            )
        }

        assertEquals(NOTE_DRAFT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "다른 사용자의 임시 저장은 NOTE_DRAFT_NOT_FOUND 예외가 발생한다.")
    fun otherUserNoteDraftTest() {
        insertNoteDraft(
            userSeq = OTHER_USER_SEQ,
            recipientUserSeq = null,
            content = "다른 사람이 작성 중",
            savedAt = SENT_AT
        )

        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findNoteDraftByDraftId(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                draftId = DRAFT_ID,
                now = SENT_AT.toInstant(UTC)
            )
        }

        assertEquals(NOTE_DRAFT_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "임시 저장 목록은 최근에 저장한 순서로 받는 사람 이름과 미리 보기를 함께 조회한다.")
    fun noteDraftSummariesTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = null,
            content = "먼저 저장",
            savedAt = SENT_AT,
            draftId = "7cd31c1b-787d-4691-9d24-7764b9a39015"
        )
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "나중에 저장",
            savedAt = SENT_AT.plusMinutes(1),
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337"
        )

        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT.toInstant(UTC)
        )

        assertAll(
            { assertEquals(listOf("615d7027-7dc2-49b7-a952-9e341fb39337", "7cd31c1b-787d-4691-9d24-7764b9a39015"), drafts.map { it.draftId }) },
            { assertEquals(RECIPIENT_USER_SEQ, drafts[0].recipientUserSeq) },
            { assertEquals("민서", drafts[0].recipientNickname) },
            { assertEquals("나중에 저장", drafts[0].contentHead) },
            { assertEquals(SENT_AT.plusMinutes(1), drafts[0].savedAt) },
            { assertNull(drafts[1].recipientUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "저장 시각이 같으면 나중에 저장한 임시 저장을 먼저 조회한다.")
    fun noteDraftSummariesSameSavedAtOrderTest() {
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = null,
            content = "먼저 생성",
            savedAt = SENT_AT,
            draftId = "7cd31c1b-787d-4691-9d24-7764b9a39015"
        )
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = null,
            content = "나중에 생성",
            savedAt = SENT_AT,
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337"
        )

        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT.toInstant(UTC)
        )

        assertEquals(listOf("나중에 생성", "먼저 생성"), drafts.map { it.contentHead })
    }

    @Test
    @DisplayName(value = "임시 저장 목록에는 다른 사용자의 임시 저장과 저장한 지 90일이 된 임시 저장을 포함하지 않는다.")
    fun noteDraftSummariesExcludeOtherUserAndExpiredTest() {
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = null,
            content = "내 임시 저장",
            savedAt = SENT_AT.plusDays(1),
            draftId = "7cd31c1b-787d-4691-9d24-7764b9a39015"
        )
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = null,
            content = "만료된 임시 저장",
            savedAt = SENT_AT,
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337"
        )
        insertNoteDraft(
            userSeq = OTHER_USER_SEQ,
            recipientUserSeq = null,
            content = "다른 사람의 임시 저장",
            savedAt = SENT_AT.plusDays(1)
        )

        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT.plusDays(90).toInstant(UTC)
        )

        assertEquals(listOf("내 임시 저장"), drafts.map { it.contentHead })
    }

    @Test
    @DisplayName(value = "친구가 아니거나 차단한 받는 사람은 임시 저장 목록에서 번호와 이름을 숨긴다.")
    fun noteDraftSummariesHiddenRecipientTest() {
        insertFriends(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ, deleted = false)
        insertUserBlock(blockerUserSeq = SENDER_USER_SEQ, blockedUserSeq = RECIPIENT_USER_SEQ)
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "차단한 친구",
            savedAt = SENT_AT,
            draftId = "7cd31c1b-787d-4691-9d24-7764b9a39015"
        )
        insertNoteDraft(
            userSeq = SENDER_USER_SEQ,
            recipientUserSeq = OTHER_USER_SEQ,
            content = "친구가 아닌 사람",
            savedAt = SENT_AT.plusMinutes(1),
            draftId = "615d7027-7dc2-49b7-a952-9e341fb39337"
        )

        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT.toInstant(UTC)
        )

        assertAll(
            { assertEquals(2, drafts.size) },
            { assertEquals(listOf(null, null), drafts.map { it.recipientUserSeq }) },
            { assertEquals(listOf(null, null), drafts.map { it.recipientNickname }) }
        )
    }

    @Test
    @DisplayName(value = "임시 저장이 없으면 빈 목록을 조회한다.")
    fun emptyNoteDraftSummariesTest() {
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = SENT_AT.toInstant(UTC)
        )

        assertEquals(emptyList<Any>(), drafts)
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 그 사람이 보낸 쪽지는 조회하지 않는다.")
    fun blockedSenderNoteSummariesTest() {
        insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "차단한 사람이 보낸 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        val otherNoteSeq = insertNote(
            senderUserSeq = OTHER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "다른 친구가 보낸 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(otherNoteSeq), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람의 차단을 해제했으면 그 사람이 보낸 쪽지를 다시 조회한다.")
    fun unblockedSenderNoteSummariesTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "차단을 해제한 사람이 보낸 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )
        updateUserBlockDeleted()

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(noteSeq), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "보낸 사람이 받는 사람을 차단했으면 받는 사람은 받은 쪽지를 그대로 조회한다.")
    fun senderBlockedRecipientNoteSummariesTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "보낸 뒤 받는 사람을 차단한 쪽지",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = SENDER_USER_SEQ,
            blockedUserSeq = RECIPIENT_USER_SEQ
        )

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
        )

        assertEquals(listOf(noteSeq), notes.map { it.noteSeq })
    }

    @Test
    @DisplayName(value = "받은 사람이 받은 쪽지를 상세 조회하면 본문과 서명을 응답하고 읽은 시각은 저장하지 않는다.")
    fun receivedNoteDetailTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "늘 도와줘서 고마워",
            createdAt = SENT_AT,
            readAt = null
        )

        val note = noteQueryService.findReceivedNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            now = NOW
        )

        assertAll(
            { assertEquals(noteSeq, note.noteSeq) },
            { assertEquals(SENDER_NICKNAME, note.senderNickname) },
            { assertEquals("늘 도와줘서 고마워", note.content) },
            { assertEquals("지민", note.signature) },
            { assertEquals(SENT_AT, note.receivedAt) },
            { assertNull(note.readAt) },
            { assertNull(findNoteReadAt(noteSeq = noteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 받은 쪽지 상세 조회를 하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun senderReceivedNoteDetailRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )

        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findReceivedNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                noteSeq = noteSeq,
                now = NOW
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 그 사람이 보낸 쪽지를 상세 조회할 때 NOTE_NOT_FOUND 예외가 발생한다.")
    fun blockedSenderNoteDetailRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )

        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findReceivedNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = noteSeq,
                now = NOW
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "없는 쪽지를 상세 조회하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun missingNoteDetailRejectionTest() {
        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findReceivedNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = MISSING_NOTE_SEQ,
                now = NOW
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "보낸 사람이 보낸 쪽지를 상세 조회하면 본문, 서명, 받는 사람 이름, 읽은 시각을 응답하고 읽은 시각은 저장하지 않는다.")
    fun sentNoteDetailTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "늘 도와줘서 고마워",
            createdAt = SENT_AT,
            readAt = SENT_AT.plusHours(1)
        )

        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = NOW
        )

        assertAll(
            { assertEquals(noteSeq, note.noteSeq) },
            { assertEquals(RECIPIENT_USER_SEQ, note.recipientUserSeq) },
            { assertEquals("민서", note.recipientNickname) },
            { assertEquals("늘 도와줘서 고마워", note.content) },
            { assertEquals("지민", note.signature) },
            { assertEquals(SENT_AT, note.sentAt) },
            { assertEquals(SENT_AT.plusHours(1), note.readAt) }
        )
    }

    @Test
    @DisplayName(value = "받은 사람이 보낸 쪽지 상세 조회를 하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun recipientSentNoteDetailRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )

        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findSentNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = noteSeq,
                now = NOW
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 사람이 휴지통으로 옮기고 영구 삭제하고 신고한 쪽지도 보낸 사람은 상세 조회한다.")
    fun recipientRemovedSentNoteDetailTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = noteSeq,
            trashedAt = SENT_AT.plusDays(1)
        )
        updateNoteRecipientDeletedAt(
            noteSeq = noteSeq,
            deletedAt = SENT_AT.plusDays(2)
        )
        updateNoteReportedAt(
            noteSeq = noteSeq,
            reportedAt = SENT_AT.plusDays(3)
        )

        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = NOW
        )

        assertEquals(noteSeq, note.noteSeq)
    }

    @Test
    @DisplayName(value = "받은 사람이 탈퇴했으면 받는 사람 이름 없이 보낸 쪽지를 상세 조회한다.")
    fun withdrawnRecipientSentNoteDetailTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        updateUserDeleted(userSeq = RECIPIENT_USER_SEQ)

        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = NOW
        )

        assertNull(note.recipientNickname)
    }

    @Test
    @DisplayName(value = "보낸 사람이 받은 사람을 차단했으면 그 사람에게 보낸 쪽지를 상세 조회할 때 NOTE_NOT_FOUND 예외가 발생한다.")
    fun blockedRecipientSentNoteDetailRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = SENDER_USER_SEQ,
            blockedUserSeq = RECIPIENT_USER_SEQ
        )

        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findSentNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                noteSeq = noteSeq,
                now = NOW
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "보낸 사람이 받은 사람의 차단을 해제했으면 그 사람에게 보낸 쪽지를 다시 상세 조회한다.")
    fun unblockedRecipientSentNoteDetailTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = SENDER_USER_SEQ,
            blockedUserSeq = RECIPIENT_USER_SEQ
        )
        updateUserBlockDeleted()

        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = NOW
        )

        assertEquals(noteSeq, note.noteSeq)
    }

    @Test
    @DisplayName(value = "받은 사람이 보낸 사람을 차단했으면 보낸 사람은 보낸 쪽지를 그대로 상세 조회한다.")
    fun recipientBlockedSenderSentNoteDetailTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )

        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = NOW
        )

        assertEquals(noteSeq, note.noteSeq)
    }

    @Test
    @DisplayName(value = "없는 쪽지를 보낸 쪽지 상세 조회하면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun missingSentNoteDetailRejectionTest() {
        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findSentNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                noteSeq = MISSING_NOTE_SEQ,
                now = NOW
            )
        }

        assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 쪽지를 검색하면 본문 전체, 보낸 사람 닉네임, 서명에 검색어가 포함된 쪽지를 최근 순서로 조회한다.")
    fun receivedNoteSearchTest() {
        val bodySeq = insertSearchNote(content = "가".repeat(n = CONTENT_HEAD_MAX_LENGTH) + "끝에 쓴 민서")
        val nicknameSeq = insertSearchNote(senderUserSeq = OTHER_USER_SEQ, content = "생일 축하해")
        insertSearchNote(content = "관계없는 본문")

        assertAll(
            { assertEquals(listOf(bodySeq), searchReceived(keyword = "쓴 민서")) },
            { assertEquals(listOf(nicknameSeq), searchReceived(keyword = "서준")) },
            { assertEquals(3, searchReceived(keyword = "지민").size) }
        )
    }

    @Test
    @DisplayName(value = "보낸 쪽지를 검색하면 본문, 받은 사람 닉네임, 서명에 검색어가 포함된 내 쪽지만 최근 순서로 조회한다.")
    fun sentNoteSearchTest() {
        val firstSeq = insertSearchNote(content = "첫 번째 Thanks")
        val secondSeq = insertSearchNote(recipientUserSeq = OTHER_USER_SEQ, content = "두 번째 thanks")
        insertSearchNote(
            senderUserSeq = OTHER_USER_SEQ,
            content = "다른 사람의 thanks"
        )

        assertAll(
            { assertEquals(listOf(secondSeq, firstSeq), searchSent(keyword = "THANKS")) },
            { assertEquals(listOf(firstSeq), searchSent(keyword = "민서")) },
            { assertEquals(listOf(secondSeq, firstSeq), searchSent(keyword = "지민")) }
        )
    }

    @Test
    @DisplayName(value = "검색어의 %, _, !, 역슬래시와 이모지는 글자 그대로 검색한다.")
    fun noteSearchSpecialCharacterTest() {
        val contents = listOf("100% 만족", "a_b", "정말!", "c\\d", "좋아 😀", "축하 🎉")
        val noteSeqs = contents.map { insertSearchNote(content = it) }
        insertSearchNote(content = "100점 만족 axb cd")

        val results = listOf("0%", "a_b", "!", "\\", "😀", "🎉").map { searchReceived(keyword = it) }

        assertEquals(noteSeqs.map { listOf(it) }, results)
    }

    @Test
    @DisplayName(value = "검색 결과도 이전 응답의 마지막 쪽지 식별자보다 먼저 주고받은 쪽지를 limit 개수만큼 조회한다.")
    fun noteSearchNextPageTest() {
        val noteSeqs = (1..3).map { insertSearchNote(content = "고마워 $it") }
        insertSearchNote(content = "관계없는 본문")

        val cursor = Cursor(
            index = noteSeqs[2],
            limit = 1
        )

        assertAll(
            { assertEquals(listOf(noteSeqs[1]), searchReceived(keyword = "고마워", cursor = cursor)) },
            { assertEquals(listOf(noteSeqs[1]), searchSent(keyword = "고마워", cursor = cursor)) }
        )
    }

    @Test
    @DisplayName(value = "휴지통으로 옮기거나 영구 삭제하거나 신고한 쪽지는 받은 쪽지 검색에서 제외하고 보낸 쪽지 검색에서는 조회한다.")
    fun hiddenReceivedNoteSearchTest() {
        val noteSeqs = (1..4).map { insertSearchNote(content = "고마워 $it") }
        updateNoteRecipientTrashedAt(noteSeq = noteSeqs[0], trashedAt = SENT_AT)
        updateNoteRecipientDeletedAt(noteSeq = noteSeqs[1], deletedAt = SENT_AT)
        updateNoteReportedAt(noteSeq = noteSeqs[2], reportedAt = SENT_AT)

        assertAll(
            { assertEquals(listOf(noteSeqs[3]), searchReceived(keyword = "고마워")) },
            { assertEquals(noteSeqs.reversed(), searchSent(keyword = "고마워")) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 휴지통으로 옮긴 쪽지는 보낸 쪽지 검색에서만 제외한다.")
    fun hiddenSentNoteSearchTest() {
        val noteSeq = insertSearchNote(content = "고마워")
        updateNoteSenderTrashedAt(noteSeq = noteSeq, trashedAt = SENT_AT)

        assertAll(
            { assertTrue(searchSent(keyword = "고마워").isEmpty()) },
            { assertEquals(listOf(noteSeq), searchReceived(keyword = "고마워")) }
        )
    }

    @Test
    @DisplayName(value = "차단한 사용자와 주고받은 쪽지는 차단한 사람의 검색에서만 제외한다.")
    fun blockedUserNoteSearchTest() {
        val noteSeq = insertSearchNote(content = "고마워")
        insertUserBlock(
            blockerUserSeq = RECIPIENT_USER_SEQ,
            blockedUserSeq = SENDER_USER_SEQ
        )
        val receivedByBlocker = searchReceived(keyword = "고마워")
        val sentByBlocked = searchSent(keyword = "고마워")
        insertUserBlock(
            blockerUserSeq = SENDER_USER_SEQ,
            blockedUserSeq = RECIPIENT_USER_SEQ
        )

        assertAll(
            { assertTrue(receivedByBlocker.isEmpty()) },
            { assertEquals(listOf(noteSeq), sentByBlocked) },
            { assertTrue(searchSent(keyword = "고마워").isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "상대방이 탈퇴한 쪽지는 닉네임으로 검색되지 않고 본문으로는 검색된다.")
    fun withdrawnUserNoteSearchTest() {
        val noteSeq = insertSearchNote(
            senderUserSeq = OTHER_USER_SEQ,
            content = "고마워"
        )
        updateUserDeleted(userSeq = OTHER_USER_SEQ)

        assertAll(
            { assertTrue(searchReceived(keyword = "서준").isEmpty()) },
            { assertEquals(listOf(noteSeq), searchReceived(keyword = "고마워")) }
        )
    }

    private fun insertSearchNote(
        content: String,
        senderUserSeq: Long = SENDER_USER_SEQ,
        recipientUserSeq: Long = RECIPIENT_USER_SEQ
    ): Long {
        return insertNote(
            senderUserSeq = senderUserSeq,
            recipientUserSeq = recipientUserSeq,
            content = content,
            createdAt = SENT_AT,
            readAt = null
        )
    }

    private fun searchReceived(
        keyword: String,
        cursor: Cursor = Cursor(index = null, limit = 20)
    ): List<Long> {
        return noteQueryService.findReceivedNoteSummariesByKeywordAndCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            keyword = keyword,
            cursor = cursor
        ).map { it.noteSeq }
    }

    private fun searchSent(
        keyword: String,
        cursor: Cursor = Cursor(index = null, limit = 20)
    ): List<Long> {
        return noteQueryService.findSentNoteSummariesByKeywordAndCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            keyword = keyword,
            cursor = cursor
        ).map { it.noteSeq }
    }

    @Test
    @DisplayName(value = "휴지통 보관 기간이 지나기 전에는 받은 쪽지를 상세 조회하고, 지나면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun expiredTrashReceivedNoteDetailRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteRecipientTrashedAt(
            noteSeq = noteSeq,
            trashedAt = SENT_AT
        )
        val expiredAt = SENT_AT.toInstant(UTC).plus(TRASH_PERIOD)

        val note = noteQueryService.findReceivedNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = noteSeq,
            now = expiredAt.minusSeconds(1)
        )
        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findReceivedNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
                noteSeq = noteSeq,
                now = expiredAt
            )
        }

        assertAll(
            { assertEquals(noteSeq, note.noteSeq) },
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) }
        )
    }

    @Test
    @DisplayName(value = "휴지통 보관 기간이 지나기 전에는 보낸 쪽지를 상세 조회하고, 지나면 NOTE_NOT_FOUND 예외가 발생한다.")
    fun expiredTrashSentNoteDetailRejectionTest() {
        val noteSeq = insertNote(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )
        updateNoteSenderTrashedAt(
            noteSeq = noteSeq,
            trashedAt = SENT_AT
        )
        val expiredAt = SENT_AT.toInstant(UTC).plus(TRASH_PERIOD)

        val note = noteQueryService.findSentNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            noteSeq = noteSeq,
            now = expiredAt.minusSeconds(1)
        )
        val exception = assertThrows<NoteTypeException> {
            noteQueryService.findSentNoteDetailByNoteSeq(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                noteSeq = noteSeq,
                now = expiredAt
            )
        }

        assertAll(
            { assertEquals(noteSeq, note.noteSeq) },
            { assertEquals(NOTE_NOT_FOUND, exception.codeAndMessage) }
        )
    }
}
