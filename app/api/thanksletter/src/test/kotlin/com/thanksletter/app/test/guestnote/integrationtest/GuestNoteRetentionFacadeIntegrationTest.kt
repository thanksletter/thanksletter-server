package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.app.core.note.facade.NoteRetentionFacade
import com.thanksletter.app.core.note.facade.NoteRetentionFacade.Companion.BATCH_SIZE
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy.LINK_VALID_DURATION
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteQueryRepository
import com.thanksletter.storage.rdb.core.note.repository.NoteQueryRepository
import java.time.Instant
import java.time.temporal.ChronoUnit.DAYS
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
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-000000000101"
        private const val OTHER_FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-000000000102"
    }

    @Autowired
    private lateinit var noteRetentionFacade: NoteRetentionFacade

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

    @Autowired
    private lateinit var guestNoteQueryRepository: GuestNoteQueryRepository

    @Autowired
    private lateinit var noteQueryRepository: NoteQueryRepository

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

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
    @DisplayName(value = "수락 전이고 만료 시각이 현재인 비회원 쪽지는 사진과 함께 삭제하고 1초 뒤 만료되는 비회원 쪽지는 남긴다.")
    fun expiredUnacceptedGuestNoteDeleteTest() {
        val firstImageUploadCreateCommand = ImageUploadCreateCommand(
            fileId = FILE_ID,
            objectKey = "notes/$FILE_ID.png",
            contentType = "image/png",
            fileSize = 10L
        )
        val secondImageUploadCreateCommand = ImageUploadCreateCommand(
            fileId = OTHER_FILE_ID,
            objectKey = "notes/$OTHER_FILE_ID.png",
            contentType = "image/png",
            fileSize = 10L
        )
        imageCommandService.createImageUploads(
            userSeq = SENDER_USER_SEQ,
            commands = listOf(firstImageUploadCreateCommand, secondImageUploadCreateCommand)
        )
        val expiredSendCommand = GuestNoteSendCommand(
            content = "본문",
            signature = "지민",
            password = null,
            fileIds = listOf(FILE_ID),
            sentAt = NOW.minus(LINK_VALID_DURATION)
        )
        val expired = guestNoteCommandService.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = expiredSendCommand
        )
        val remainingSendCommand = GuestNoteSendCommand(
            content = "본문",
            signature = "지민",
            password = null,
            fileIds = listOf(OTHER_FILE_ID),
            sentAt = NOW.minus(LINK_VALID_DURATION).plusSeconds(1)
        )
        val remaining = guestNoteCommandService.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = remainingSendCommand
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        val guestNoteSeqs = guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(expired.guestNoteSeq, remaining.guestNoteSeq))
        val imagesByGuestNoteSeq = imageQueryService.findImagesByImageTypeAndTargetSeqs(
            imageType = GUEST_NOTE,
            targetSeqs = listOf(expired.guestNoteSeq, remaining.guestNoteSeq)
        )
        assertAll(
            { assertEquals(1, result.unacceptedGuestNoteCount) },
            { assertEquals(0, result.acceptedGuestNoteCount) },
            { assertEquals(listOf(remaining.guestNoteSeq), guestNoteSeqs) },
            { assertEquals(setOf(remaining.guestNoteSeq), imagesByGuestNoteSeq.keys) }
        )
    }

    @Test
    @DisplayName(value = "수락 전 비회원 쪽지가 한 번에 처리하는 양보다 1개 많아도 만료된 쪽지를 모두 삭제한다.")
    fun expiredUnacceptedGuestNotesOverBatchSizeDeleteTest() {
        val command = GuestNoteSendCommand(
            content = "본문",
            signature = "지민",
            password = null,
            fileIds = emptyList(),
            sentAt = NOW.minus(LINK_VALID_DURATION).minus(1, DAYS)
        )
        val guestNoteSeqs = (0..BATCH_SIZE).map {
            guestNoteCommandService.sendGuestNote(
                tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
                command = command
            ).guestNoteSeq
        }

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(BATCH_SIZE + 1, result.unacceptedGuestNoteCount) },
            { assertTrue(guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = guestNoteSeqs).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "수락한 만료 비회원 쪽지는 비회원 쪽지만 삭제하고 받은 쪽지와 쪽지 사진은 그대로 둔다.")
    fun expiredAcceptedGuestNoteDeleteTest() {
        val imageUploadCreateCommand = ImageUploadCreateCommand(
            fileId = FILE_ID,
            objectKey = "notes/$FILE_ID.png",
            contentType = "image/png",
            fileSize = 10L
        )
        imageCommandService.createImageUploads(
            userSeq = SENDER_USER_SEQ,
            commands = listOf(imageUploadCreateCommand)
        )
        val guestNoteSendCommand = GuestNoteSendCommand(
            content = "본문",
            signature = "지민",
            password = null,
            fileIds = listOf(FILE_ID),
            sentAt = NOW.minus(LINK_VALID_DURATION).minusSeconds(1)
        )
        val sent = guestNoteCommandService.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = guestNoteSendCommand
        )
        val guestNoteAcceptCommand = GuestNoteAcceptCommand(
            linkToken = sent.linkToken,
            password = null,
            acceptedAt = NOW.minus(10, DAYS)
        )
        val accepted = guestNoteFacade.acceptGuestNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = guestNoteAcceptCommand
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = accepted.noteSeq
        )
        assertAll(
            { assertEquals(1, result.acceptedGuestNoteCount) },
            { assertEquals(0, result.unacceptedGuestNoteCount) },
            { assertTrue(guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(sent.guestNoteSeq)).isEmpty()) },
            { assertEquals(listOf(accepted.noteSeq), noteQueryRepository.findSeqsBySeqs(noteSeqs = listOf(accepted.noteSeq))) },
            { assertEquals(listOf(FILE_ID), images.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "수락한 비회원 쪽지가 아직 만료되지 않았으면 삭제하지 않는다.")
    fun notExpiredAcceptedGuestNoteKeepTest() {
        val guestNoteSendCommand = GuestNoteSendCommand(
            content = "본문",
            signature = "지민",
            password = null,
            fileIds = emptyList(),
            sentAt = NOW.minus(LINK_VALID_DURATION).plusSeconds(1)
        )
        val sent = guestNoteCommandService.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = guestNoteSendCommand
        )
        val guestNoteAcceptCommand = GuestNoteAcceptCommand(
            linkToken = sent.linkToken,
            password = null,
            acceptedAt = NOW.minus(10, DAYS)
        )
        guestNoteFacade.acceptGuestNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = guestNoteAcceptCommand
        )

        val result = noteRetentionFacade.deleteExpiredNotes(now = NOW)

        assertAll(
            { assertEquals(0, result.acceptedGuestNoteCount) },
            { assertEquals(listOf(sent.guestNoteSeq), guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(sent.guestNoteSeq))) }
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
            { assertEquals(listOf(result.guestNoteSeq), guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(deleted.guestNoteSeq, result.guestNoteSeq))) }
        )
    }
}
