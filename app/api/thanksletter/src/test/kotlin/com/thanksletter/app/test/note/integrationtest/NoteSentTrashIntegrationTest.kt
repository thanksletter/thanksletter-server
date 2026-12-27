package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
import com.thanksletter.app.core.note.exception.NoteNotFoundException
import com.thanksletter.app.core.note.facade.NoteRetentionFacade
import com.thanksletter.modules.api.paging.Cursor
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 보낸 쪽지 삭제, 복원, 영구 삭제, 휴지통 조회 통합 테스트")
internal class NoteSentTrashIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val SIGNATURE = "지민"
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 12, 1, 12, 0)
        private val TRASHED_AT: Instant = Instant.parse("2026-12-03T12:00:00Z")
        private val STORED_TRASHED_AT: LocalDateTime = LocalDateTime.ofInstant(TRASHED_AT, UTC)
        private val NOW: Instant = Instant.parse("2026-12-10T00:00:00Z")
        private val STORED_NOW: LocalDateTime = LocalDateTime.ofInstant(NOW, UTC)
    }

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteTrashCommandService: NoteTrashCommandUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var noteRetentionFacade: NoteRetentionFacade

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
    @DisplayName(value = "보낸 쪽지를 삭제하면 보낸 사람의 목록에서만 제외하고 받은 사람의 목록에는 남긴다.")
    fun sentNoteRemoveTest() {
        val noteSeq = insertSentNote()

        removeSentNotes(userSeq = SENDER_USER_SEQ, noteSeq = noteSeq)

        assertAll(
            { assertEquals(listOf(noteSeq to STORED_TRASHED_AT), findTrashNotes(index = null).map { it.noteSeq to it.trashedAt }) },
            { assertEquals(emptyList<Long>(), findSentNoteSeqs()) },
            { assertEquals(listOf(noteSeq), findReceivedNoteSeqs()) }
        )
    }

    @Test
    @DisplayName(value = "받은 사람이 보낸 쪽지 삭제를 요청하면 NOTE_NOT_FOUND 예외가 발생하고 휴지통으로 옮기지 않는다.")
    fun recipientSentNoteRemoveRejectionTest() {
        val noteSeq = insertSentNote()

        assertThrows(NoteNotFoundException::class.java) {
            removeSentNotes(userSeq = RECIPIENT_USER_SEQ, noteSeq = noteSeq)
        }

        assertAll(
            { assertEquals(0L, countTrashNotes()) },
            { assertEquals(listOf(noteSeq), findSentNoteSeqs()) }
        )
    }

    @Test
    @DisplayName(value = "휴지통 목록은 보낸 쪽지와 받은 쪽지를 최근 순서로 함께 조회하고 다음 페이지로 이어진다.")
    fun mixedTrashNoteSummariesTest() {
        val firstSentNoteSeq = insertSentNote()
        val receivedNoteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = RECIPIENT_USER_SEQ,
            recipientUserSeq = SENDER_USER_SEQ,
            content = "받은 쪽지",
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        val receivedNoteSeq = noteCommandService.createNoteByGuestNote(command = receivedNoteCreateCommand)
        val secondSentNoteSeq = insertSentNote()
        val firstSentNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(firstSentNoteSeq),
            trashedAt = TRASHED_AT
        )
        noteTrashCommandService.removeSentNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = firstSentNoteRemoveCommand
        )
        val receivedNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(receivedNoteSeq),
            trashedAt = TRASHED_AT
        )
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = receivedNoteRemoveCommand
        )
        val secondSentNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(secondSentNoteSeq),
            trashedAt = TRASHED_AT
        )
        noteTrashCommandService.removeSentNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = secondSentNoteRemoveCommand
        )

        val firstPage = findTrashNotes(index = null)
        val secondPage = findTrashNotes(index = firstPage.last().noteSeq)

        assertAll(
            { assertEquals(listOf(secondSentNoteSeq, receivedNoteSeq), firstPage.map { it.noteSeq }) },
            { assertEquals(listOf(firstSentNoteSeq), secondPage.map { it.noteSeq }) },
            { assertEquals("민서", firstPage[0].recipientNickname) },
            { assertEquals("민서", firstPage[1].senderNickname) },
            { assertEquals(3L, countTrashNotes()) }
        )
    }

    @Test
    @DisplayName(value = "휴지통의 보낸 쪽지를 복원하면 보낸 쪽지 목록에서 다시 조회한다.")
    fun sentTrashNoteRestoreTest() {
        val noteSeq = insertSentTrashNote()

        val command = NoteRestoreCommand(
            noteSeqs = listOf(noteSeq),
            restoredAt = NOW
        )
        noteTrashCommandService.restoreTrashNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(0L, countTrashNotes()) },
            { assertEquals(listOf(noteSeq), findSentNoteSeqs()) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 복원해도 받은 사람이 휴지통으로 옮긴 시각은 유지한다.")
    fun recipientTrashKeptOnSenderRestoreTest() {
        val noteSeq = insertSentTrashNote()
        val noteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT
        )
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )

        val command = NoteRestoreCommand(
            noteSeqs = listOf(noteSeq),
            restoredAt = NOW
        )
        noteTrashCommandService.restoreTrashNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val cursor = Cursor(
            index = null,
            limit = 10
        )
        val recipientTrashNotes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor,
            now = NOW
        )

        assertAll(
            { assertEquals(listOf(noteSeq), findSentNoteSeqs()) },
            { assertEquals(listOf(noteSeq to STORED_TRASHED_AT), recipientTrashNotes.map { it.noteSeq to it.trashedAt }) }
        )
    }

    @Test
    @DisplayName(value = "휴지통의 보낸 쪽지를 영구 삭제하면 보낸 사람은 조회할 수 없고 받은 사람은 그대로 조회한다.")
    fun sentTrashNotePermanentDeleteTest() {
        val noteSeq = insertSentTrashNote()

        val command = NotePermanentDeleteCommand(
            noteSeqs = listOf(noteSeq),
            deletedAt = NOW
        )
        noteTrashCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(STORED_NOW, findNoteSenderDeletedAt(noteSeq = noteSeq)) },
            { assertEquals(0L, countTrashNotes()) },
            { assertEquals(emptyList<Long>(), findSentNoteSeqs()) },
            { assertEquals(listOf(noteSeq), findReceivedNoteSeqs()) },
            {
                assertThrows(NoteNotFoundException::class.java) {
                    noteQueryService.findSentNoteDetailByNoteSeq(
                        tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                        noteSeq = noteSeq,
                        now = NOW
                    )
                }
            }
        )
    }

    @Test
    @DisplayName(value = "휴지통을 비우면 휴지통의 보낸 쪽지만 영구 삭제하고 보낸 쪽지 목록은 그대로 둔다.")
    fun sentTrashEmptyTest() {
        val trashNoteSeq = insertSentTrashNote()
        val sentNoteSeq = insertSentNote()

        noteTrashCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            deletedAt = NOW
        )

        assertAll(
            { assertEquals(STORED_NOW, findNoteSenderDeletedAt(noteSeq = trashNoteSeq)) },
            { assertEquals(null, findNoteSenderDeletedAt(noteSeq = sentNoteSeq)) },
            { assertEquals(null, findNoteRecipientDeletedAt(noteSeq = trashNoteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "휴지통으로 옮긴 지 30일이 된 보낸 쪽지는 영구 삭제하고 30일에서 1초 모자란 쪽지는 남긴다.")
    fun expiredSentTrashNoteDeleteTest() {
        val expiredNoteSeq = insertSentNote()
        val remainingNoteSeq = insertSentNote()
        val expiredNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(expiredNoteSeq),
            trashedAt = STORED_NOW.minusDays(30).toInstant(UTC)
        )
        noteTrashCommandService.removeSentNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = expiredNoteRemoveCommand
        )
        val remainingNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(remainingNoteSeq),
            trashedAt = STORED_NOW.minusDays(30).plusSeconds(1).toInstant(UTC)
        )
        noteTrashCommandService.removeSentNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = remainingNoteRemoveCommand
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(1, result.trashNoteCount) },
            { assertNotNull(findNoteSenderDeletedAt(noteSeq = expiredNoteSeq)) },
            { assertEquals(null, findNoteRecipientDeletedAt(noteSeq = expiredNoteSeq)) },
            { assertEquals(null, findNoteSenderDeletedAt(noteSeq = remainingNoteSeq)) }
        )
    }

    private fun removeSentNotes(
        userSeq: Long,
        noteSeq: Long
    ) {
        val command = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT
        )
        noteTrashCommandService.removeSentNotes(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            command = command
        )
    }

    private fun findSentNoteSeqs(): List<Long> {
        return noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = Cursor(index = null, limit = 10)
        ).map { it.noteSeq }
    }

    private fun findReceivedNoteSeqs(): List<Long> {
        return noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = Cursor(index = null, limit = 10)
        ).map { it.noteSeq }
    }

    private fun findTrashNotes(index: Long?) = noteQueryService.findTrashNoteSummariesByCursor(
        tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
        cursor = Cursor(index = index, limit = 2),
        now = NOW
    )

    private fun countTrashNotes(): Long {
        return noteQueryService.countTrashNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            now = NOW
        )
    }

    private fun insertSentNote(): Long {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "보낸 쪽지",
            signature = SIGNATURE,
            sentAt = SENT_AT.toInstant(UTC)
        )
        return noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
    }

    private fun insertSentTrashNote(): Long {
        val noteSeq = insertSentNote()
        removeSentNotes(
            userSeq = SENDER_USER_SEQ,
            noteSeq = noteSeq
        )
        return noteSeq
    }
}
