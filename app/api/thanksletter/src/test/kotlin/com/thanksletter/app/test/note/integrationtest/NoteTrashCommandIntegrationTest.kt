package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.note.NoteReportReason.HARASSMENT
import com.thanksletter.domain.note.NoteReportStatus.DISMISSED
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity
import com.thanksletter.storage.rdb.core.note.repository.NoteCommandRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteReportCommandRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 쪽지 삭제, 복원, 영구 삭제, 휴지통 비우기 통합 테스트")
internal class NoteTrashCommandIntegrationTest : DatabaseTestBase() {

    companion object {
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
        private val STORED_TRASHED_AT: LocalDateTime = LocalDateTime.of(2026, 12, 3, 12, 0)
        private val RESTORED_AT: Instant = Instant.parse("2026-12-10T00:00:00Z")
        private val DELETED_AT: Instant = Instant.parse("2026-12-04T12:00:00Z")
        private val REPORTED_AT: Instant = Instant.parse("2026-12-06T12:00:00Z")
    }

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteTrashCommandService: NoteTrashCommandUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var noteCommandRepository: NoteCommandRepository

    @Autowired
    private lateinit var noteReportCommandRepository: NoteReportCommandRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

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
    @DisplayName(value = "받은 쪽지 두 개를 12시 0분 0.6초에 삭제하면 두 쪽지 모두 휴지통으로 옮긴 시각을 12시 0분 0초로 저장한다.")
    fun receivedNotesTrashTest() {
        val noteSeqs = insertReceivedNotes(count = 2)

        val command = NoteRemoveCommand(
            noteSeqs = noteSeqs,
            trashedAt = TRASHED_AT
        )
        noteTrashCommandService.removeReceivedNotes(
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
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = firstNoteRemoveCommand
        )

        val secondNoteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = TRASHED_AT.plus(Duration.ofDays(1))
        )
        noteTrashCommandService.removeReceivedNotes(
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
            noteTrashCommandService.removeReceivedNotes(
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
            noteTrashCommandService.removeReceivedNotes(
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
        noteTrashCommandService.removeReceivedNotes(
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
            noteTrashCommandService.removeReceivedNotes(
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
        noteTrashCommandService.restoreTrashNotes(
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
        noteTrashCommandService.restoreTrashNotes(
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
        noteTrashCommandService.restoreTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        noteTrashCommandService.restoreTrashNotes(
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
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )

        val command = NoteRestoreCommand(
            noteSeqs = listOf(noteSeq),
            restoredAt = RESTORED_AT
        )
        val exception = assertThrows<NoteTypeException> {
            noteTrashCommandService.restoreTrashNotes(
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
            noteTrashCommandService.restoreTrashNotes(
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
        noteTrashCommandService.deleteTrashNotes(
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
            noteTrashCommandService.deleteTrashNotes(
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
        noteTrashCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = firstNoteDeleteCommand
        )

        val secondNoteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(noteSeq),
            deletedAt = DELETED_AT.plus(Duration.ofDays(1))
        )
        noteTrashCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = secondNoteDeleteCommand
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findNoteRecipientDeletedAt(noteSeq = noteSeq))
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
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = otherTrashNoteRemoveCommand
        )

        noteTrashCommandService.emptyTrash(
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
        noteTrashCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteDeleteCommand
        )

        noteTrashCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            deletedAt = DELETED_AT.plus(Duration.ofDays(1))
        )

        assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findNoteRecipientDeletedAt(noteSeq = noteSeq))
    }

    @Test
    @DisplayName(value = "휴지통을 비우면 마지막 수정 시각을 삭제 시각과 같은 UTC 시각으로 저장한다.")
    fun trashEmptyLastModifiedAtTest() {
        val noteSeq = insertTrashNotes(count = 1)[0]

        noteTrashCommandService.emptyTrash(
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

        noteTrashCommandService.emptyTrash(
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
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )

        noteTrashCommandService.emptyTrash(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            deletedAt = DELETED_AT
        )

        assertNull(findNoteRecipientDeletedAt(noteSeq = noteSeq))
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
        noteTrashCommandService.emptyTrash(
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
