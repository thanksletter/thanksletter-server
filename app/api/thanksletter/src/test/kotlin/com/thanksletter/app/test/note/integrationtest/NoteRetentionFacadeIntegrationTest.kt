package com.thanksletter.app.test.note.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.app.core.image.facade.ImageRetentionFacade
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.NoteTrashCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.facade.NoteRetentionFacade
import com.thanksletter.app.core.note.facade.NoteRetentionFacade.Companion.BATCH_SIZE
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.image.ImageType.NOTE_DRAFT
import com.thanksletter.domain.note.NoteReportReason.SPAM
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteDraftQueryRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteQueryRepository
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit.SECONDS
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request
import software.amazon.awssdk.services.s3.model.PutObjectRequest

@DisplayName(value = "[IntegrationTest] 쪽지 보관 기간 정리 통합 테스트")
internal class NoteRetentionFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val RETENTION_LOCK_KEY = "lock:note-retention:all"
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val SIGNATURE = "지민"
        private val NOW: Instant = Instant.parse("2026-12-06T19:00:00Z")
        private val NOW_DATE_TIME: LocalDateTime = LocalDateTime.ofInstant(NOW, UTC)
    }

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var noteRetentionFacade: NoteRetentionFacade

    @Autowired
    private lateinit var imageRetentionFacade: ImageRetentionFacade

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var noteDraftCommandService: NoteDraftCommandUseCase

    @Autowired
    private lateinit var noteTrashCommandService: NoteTrashCommandUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var noteQueryRepository: NoteQueryRepository

    @Autowired
    private lateinit var noteDraftQueryRepository: NoteDraftQueryRepository

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var imageUploadQueryRepository: ImageUploadQueryRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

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
        createTestS3Client().use { s3Client ->
            val objects = s3Client.listObjectsV2(ListObjectsV2Request.builder().bucket(FILE_STORAGE_BUCKET).build()).contents()
            objects.forEach { s3Client.deleteObject { request -> request.bucket(FILE_STORAGE_BUCKET).key(it.key()) } }
        }
    }

    @Test
    @DisplayName(value = "다른 서버가 쪽지 보관 기간 정리를 실행하는 동안 정리를 시작하면 LockTypeException이 발생한다.")
    fun retentionLockTest() {
        val lock = redissonClient.getLock(RETENTION_LOCK_KEY)
        lock.lock()

        val result = try {
            CompletableFuture.supplyAsync {
                runCatching { noteRetentionFacade.deleteExpiredNotes(now = NOW) }
            }.get()
        } finally {
            lock.unlock()
        }

        assertTrue(result.exceptionOrNull() is LockTypeException)
    }

    @Test
    @DisplayName(value = "휴지통으로 옮긴 지 정확히 30일이 된 쪽지는 영구 삭제하고 30일에서 1초 모자란 쪽지는 남긴다.")
    fun expiredTrashNoteDeleteTest() {
        val expiredNoteSeq = insertTrashNote(trashedAt = NOW_DATE_TIME.minusDays(30))
        val remainingNoteSeq = insertTrashNote(trashedAt = NOW_DATE_TIME.minusDays(30).plusSeconds(1))

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(1, result.trashNoteCount) },
            { assertEquals(NOW_DATE_TIME, findNoteRecipientDeletedAt(noteSeq = expiredNoteSeq)) },
            { assertEquals(null, findNoteRecipientDeletedAt(noteSeq = remainingNoteSeq)) }
        )
    }

    @Test
    @DisplayName(value = "휴지통 보관 기간이 지난 쪽지가 한 번에 처리하는 양보다 1개 많아도 모두 영구 삭제한다.")
    fun expiredTrashNotesOverBatchSizeDeleteTest() {
        val noteSeqs = (0..BATCH_SIZE).map { insertTrashNote(trashedAt = NOW_DATE_TIME.minusDays(31)) }

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(BATCH_SIZE + 1, result.trashNoteCount) },
            { assertTrue(noteSeqs.all { findNoteRecipientDeletedAt(noteSeq = it) != null }) }
        )
    }

    @Test
    @DisplayName(value = "마지막으로 저장한 지 90일이 지난 임시 저장은 임시 저장 사진과 함께 삭제하고 그보다 최근 임시 저장은 남긴다.")
    fun expiredNoteDraftDeleteTest() {
        val fileId = "0193a1b2-c3d4-7e5f-8a6b-000000000001"
        val imageUploadCreateCommand = ImageUploadCreateCommand(
            fileId = fileId,
            objectKey = "notes/$fileId.png",
            contentType = "image/png",
            fileSize = 10L
        )
        imageCommandService.createImageUploads(
            userSeq = SENDER_USER_SEQ,
            commands = listOf(imageUploadCreateCommand)
        )
        val firstDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = "오래된 임시 저장",
            signature = SIGNATURE,
            fileIds = listOf(fileId),
            savedAt = NOW_DATE_TIME.minusDays(90).toInstant(UTC)
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = firstDraftSaveCommand
        )
        val secondDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = "최근 임시 저장",
            signature = SIGNATURE,
            fileIds = emptyList(),
            savedAt = NOW_DATE_TIME.minusDays(89).toInstant(UTC)
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = secondDraftSaveCommand
        )
        val expiredDraft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = NOW.minus(Duration.ofDays(1))
        )
        val remainingDraft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            draftId = DRAFT_ID,
            now = NOW
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)
        val remainingDraftSeqs = noteDraftQueryRepository.findSeqsBySeqs(noteDraftSeqs = listOf(expiredDraft.noteDraftSeq, remainingDraft.noteDraftSeq))
        val draftImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = expiredDraft.noteDraftSeq
        )

        assertAll(
            { assertEquals(1, result.noteDraftCount) },
            { assertEquals(listOf(remainingDraft.noteDraftSeq), remainingDraftSeqs) },
            { assertTrue(draftImages.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "보낸 지 3년이 지난 쪽지는 쪽지 사진과 함께 삭제하고 그보다 최근 쪽지는 남긴다.")
    fun expiredSentNoteDeleteTest() {
        val expiredNoteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "3년 전",
            signature = SIGNATURE,
            sentAt = NOW_DATE_TIME.minusYears(3).toInstant(UTC)
        )
        val expiredNoteSeq = noteCommandService.createNoteByGuestNote(command = expiredNoteCreateCommand)
        val remainingNoteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "3년이 안 된 쪽지",
            signature = SIGNATURE,
            sentAt = NOW_DATE_TIME.minusYears(3).plusSeconds(1).toInstant(UTC)
        )
        val remainingNoteSeq = noteCommandService.createNoteByGuestNote(command = remainingNoteCreateCommand)
        val expiredFileId = "0193a1b2-c3d4-7e5f-8a6b-000000000002"
        val remainingFileId = "0193a1b2-c3d4-7e5f-8a6b-000000000003"
        val imageUploadCreateCommands = listOf(expiredFileId, remainingFileId).map {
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
        val expiredImageAttachCommand = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = expiredNoteSeq,
            fileIds = listOf(expiredFileId)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = expiredImageAttachCommand
        )
        val remainingImageAttachCommand = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = remainingNoteSeq,
            fileIds = listOf(remainingFileId)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = remainingImageAttachCommand
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)
        val remainingNoteSeqs = noteQueryRepository.findSeqsBySeqs(noteSeqs = listOf(expiredNoteSeq, remainingNoteSeq))
        val images = imageQueryService.findImagesByImageTypeAndTargetSeqs(
            imageType = NOTE,
            targetSeqs = listOf(expiredNoteSeq, remainingNoteSeq)
        )

        assertAll(
            { assertEquals(1, result.sentNoteCount) },
            { assertEquals(listOf(remainingNoteSeq), remainingNoteSeqs) },
            { assertEquals(setOf(remainingNoteSeq), images.keys) }
        )
    }

    @Test
    @DisplayName(value = "발급한 지 1일이 지나도록 쪽지에 연결되지 않은 사진은 파일과 발급 기록을 삭제하고 연결된 사진과 1일이 안 된 사진은 남긴다.")
    fun unattachedPhotoDeleteTest() {
        val unattachedFileId = "0193a1b2-c3d4-7e5f-8a6b-000000000004"
        val attachedFileId = "0193a1b2-c3d4-7e5f-8a6b-000000000005"
        val recentFileId = "0193a1b2-c3d4-7e5f-8a6b-000000000006"
        insertImageUpload(
            userSeq = SENDER_USER_SEQ,
            fileId = unattachedFileId,
            createdAt = NOW_DATE_TIME.minusDays(1)
        )
        insertImageUpload(
            userSeq = SENDER_USER_SEQ,
            fileId = attachedFileId,
            createdAt = NOW_DATE_TIME.minusDays(2)
        )
        insertImageUpload(
            userSeq = SENDER_USER_SEQ,
            fileId = recentFileId,
            createdAt = NOW_DATE_TIME.minusDays(1).plusSeconds(1)
        )
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "사진",
            signature = SIGNATURE,
            sentAt = NOW_DATE_TIME.minusDays(2).toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        val imageAttachCommand = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = noteSeq,
            fileIds = listOf(attachedFileId)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = imageAttachCommand
        )
        val fileIds = listOf(unattachedFileId, attachedFileId, recentFileId)
        fileIds.forEach { putObject(fileId = it) }

        val count = imageRetentionFacade.deleteUnattachedImages(now = NOW)
        val remainingUploads = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = SENDER_USER_SEQ,
            fileIds = fileIds
        )

        assertAll(
            { assertEquals(1, count) },
            { assertEquals(setOf(attachedFileId, recentFileId), remainingUploads.map { it.fileId }.toSet()) },
            { assertFalse(existsObject(fileId = unattachedFileId)) },
            { assertTrue(existsObject(fileId = attachedFileId)) },
            { assertTrue(existsObject(fileId = recentFileId)) }
        )
    }

    @Test
    @DisplayName(value = "보낸 지 3년이 지나 삭제한 쪽지의 사진은 연결이 끊겨 사진 정리에서 파일과 발급 기록까지 삭제한다.")
    fun expiredSentNotePhotoFileDeleteTest() {
        val fileId = "0193a1b2-c3d4-7e5f-8a6b-000000000021"
        insertImageUpload(
            userSeq = SENDER_USER_SEQ,
            fileId = fileId,
            createdAt = NOW_DATE_TIME.minusYears(3).minusDays(1)
        )
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "3년 전 사진",
            signature = SIGNATURE,
            sentAt = NOW_DATE_TIME.minusYears(3).toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        val imageAttachCommand = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = noteSeq,
            fileIds = listOf(fileId)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = imageAttachCommand
        )
        putObject(fileId = fileId)

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)
        val photoCount = imageRetentionFacade.deleteUnattachedImages(now = NOW)
        val remainingUploads = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = SENDER_USER_SEQ,
            fileIds = listOf(fileId)
        )

        assertAll(
            { assertEquals(1, result.sentNoteCount) },
            { assertEquals(1, photoCount) },
            { assertTrue(remainingUploads.isEmpty()) },
            { assertFalse(existsObject(fileId = fileId)) }
        )
    }

    @Test
    @DisplayName(value = "신고 접수 상태인 쪽지는 원문과 사진을 보존하고 처리 완료 후 정리한다.")
    fun pendingReportTest() {
        val noteSeq = insertTrashNote(trashedAt = NOW_DATE_TIME.minusYears(4))
        val noteReportCommand = NoteReportCommand(
            noteSeq = noteSeq,
            reasonCode = SPAM,
            detail = null,
            reportedAt = NOW_DATE_TIME.minusDays(1).toInstant(UTC)
        )
        noteCommandService.reportReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteReportCommand
        )
        val fileId = "0193a1b2-c3d4-7e5f-8a6b-000000000010"
        insertImageUpload(userSeq = SENDER_USER_SEQ, fileId = fileId, createdAt = NOW_DATE_TIME.minusYears(4))
        val imageAttachCommand = ImageAttachCommand(
            imageType = NOTE,
            targetSeq = noteSeq,
            fileIds = listOf(fileId)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = imageAttachCommand
        )
        putObject(fileId = fileId)

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)
        imageRetentionFacade.deleteUnattachedImages(now = NOW)
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = noteSeq
        )

        assertEquals(0, result.trashNoteCount)
        assertEquals(0, result.sentNoteCount)
        assertEquals(listOf(noteSeq), noteQueryRepository.findSeqsBySeqs(noteSeqs = listOf(noteSeq)))
        assertEquals(listOf(fileId), images.map { it.fileId })
        assertTrue(existsObject(fileId = fileId))

        jdbcTemplate.update("UPDATE note_report SET status = 'RESOLVED' WHERE note_seq = ?", noteSeq)
        assertEquals(1, noteRetentionFacade.deleteExpiredNotes(now = NOW).sentNoteCount)
        assertEquals(1, imageRetentionFacade.deleteUnattachedImages(now = NOW))
        val remainingImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = noteSeq
        )

        assertTrue(noteQueryRepository.findSeqsBySeqs(noteSeqs = listOf(noteSeq)).isEmpty())
        assertTrue(remainingImages.isEmpty())
        assertFalse(existsObject(fileId = fileId))
    }

    @Test
    @DisplayName(value = "이미 삭제했거나 신고한 쪽지는 만료된 휴지통 처리에서 제외한다.")
    fun alreadyDeletedAndReportedTrashTest() {
        val deleted = insertTrashNote(trashedAt = NOW_DATE_TIME.minusDays(31))
        val reported = insertTrashNote(trashedAt = NOW_DATE_TIME.minusDays(31))
        val previous = NOW_DATE_TIME.minusDays(2)
        val noteDeleteCommand = NotePermanentDeleteCommand(
            noteSeqs = listOf(deleted),
            deletedAt = previous.toInstant(UTC)
        )
        noteTrashCommandService.deleteTrashNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteDeleteCommand
        )
        val noteReportCommand = NoteReportCommand(
            noteSeq = reported,
            reasonCode = SPAM,
            detail = null,
            reportedAt = previous.toInstant(UTC)
        )
        noteCommandService.reportReceivedNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteReportCommand
        )

        assertEquals(0, noteRetentionFacade.deleteExpiredNotes(now = NOW).trashNoteCount)
        assertEquals(previous, findNoteRecipientDeletedAt(noteSeq = deleted))
        assertEquals(null, findNoteRecipientDeletedAt(noteSeq = reported))
    }

    @Test
    @DisplayName(value = "임시 저장 갱신 트랜잭션과 정리가 겹치면 갱신한 임시 저장과 사진을 보존한다.")
    fun concurrentDraftSaveTest() {
        val fileId = "0193a1b2-c3d4-7e5f-8a6b-000000000011"
        val imageUploadCreateCommand = ImageUploadCreateCommand(
            fileId = fileId,
            objectKey = "notes/$fileId.png",
            contentType = "image/png",
            fileSize = 10L
        )
        imageCommandService.createImageUploads(
            userSeq = SENDER_USER_SEQ,
            commands = listOf(imageUploadCreateCommand)
        )
        val firstDraftSaveCommand = NoteDraftSaveCommand(
            draftId = DRAFT_ID,
            recipientUserSeq = null,
            content = "이전",
            signature = SIGNATURE,
            fileIds = listOf(fileId),
            savedAt = NOW.minus(Duration.ofDays(91))
        )
        noteDraftCommandService.saveNoteDraft(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = firstDraftSaveCommand
        )
        val secondDraftSaveCommand = firstDraftSaveCommand.copy(
            content = "갱신",
            savedAt = NOW
        )

        val started = CompletableFuture<Unit>()
        val cleanup = transactionTemplate.execute {
            noteDraftCommandService.saveNoteDraft(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = secondDraftSaveCommand
            )
            val result = CompletableFuture.supplyAsync {
                started.complete(Unit)
                noteRetentionFacade.deleteExpiredNotes(now = NOW)
            }
            started.get(5, SECONDS)
            result
        }!!

        assertEquals(0, cleanup.get(10, SECONDS).noteDraftCount)
        val draft = noteQueryService.findNoteDraftByDraftId(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            draftId = DRAFT_ID,
            now = NOW
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE_DRAFT,
            targetSeq = draft.noteDraftSeq
        )

        assertEquals("갱신", draft.content)
        assertEquals(listOf(fileId), images.map { it.fileId })
    }

    private fun insertTrashNote(trashedAt: LocalDateTime): Long {
        val noteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = SENDER_USER_SEQ,
            recipientUserSeq = RECIPIENT_USER_SEQ,
            content = "휴지통",
            signature = SIGNATURE,
            sentAt = trashedAt.minusDays(1).toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteCreateCommand)
        val noteRemoveCommand = NoteRemoveCommand(
            noteSeqs = listOf(noteSeq),
            trashedAt = trashedAt.toInstant(UTC)
        )
        noteTrashCommandService.removeReceivedNotes(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = noteRemoveCommand
        )
        return noteSeq
    }

    private fun putObject(fileId: String) {
        createTestS3Client().use {
            it.putObject(
                PutObjectRequest.builder().bucket(FILE_STORAGE_BUCKET).key("notes/$fileId.png").build(),
                RequestBody.fromBytes(ByteArray(10))
            )
        }
    }

    private fun existsObject(fileId: String): Boolean {
        createTestS3Client().use {
            val request = ListObjectsV2Request.builder()
                .bucket(FILE_STORAGE_BUCKET)
                .prefix("notes/$fileId.png")
                .build()
            return it.listObjectsV2(request).keyCount() > 0
        }
    }
}
