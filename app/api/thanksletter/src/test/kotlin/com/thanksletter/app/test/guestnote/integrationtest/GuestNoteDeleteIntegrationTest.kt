package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.image.application.dto.command.ImageUploadCreateCommand
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteQueryRepository
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 링크로 보낸 쪽지 삭제 통합 테스트")
internal class GuestNoteDeleteIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val UNKNOWN_GUEST_NOTE_SEQ = 999_999L
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private const val OTHER_FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6c"
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val VIEWED_AT: Instant = SENT_AT.plusSeconds(3_600)
        private val FIRST_PAGE = Cursor(
            index = null,
            limit = 20
        )
    }

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var guestNoteQueryRepository: GuestNoteQueryRepository

    @Autowired
    private lateinit var imageCommandService: ImageCommandUseCase

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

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
    @DisplayName(value = "링크로 보낸 쪽지를 삭제하면 링크로 열람할 때 GUEST_NOTE_NOT_FOUND 예외가 발생한다.")
    fun sentGuestNoteDeleteTest() {
        val sent = sendGuestNote()
        val remaining = sendGuestNote()

        delete(guestNoteSeq = sent.guestNoteSeq)

        val command = GuestNoteOpenCommand(
            linkToken = sent.linkToken,
            password = null,
            openedAt = VIEWED_AT
        )
        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(command = command)
        }
        assertAll(
            { assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(remaining.guestNoteSeq), guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(sent.guestNoteSeq, remaining.guestNoteSeq))) }
        )
    }

    @Test
    @DisplayName(value = "사진을 첨부한 쪽지를 삭제하면 그 쪽지의 사진 연결만 해제한다.")
    fun sentGuestNotePhotosDeleteTest() {
        val sent = sendGuestNote()
        val remaining = sendGuestNote()
        val imageUploadCommand = ImageUploadCreateCommand(
            fileId = FILE_ID,
            objectKey = "notes/$FILE_ID.png",
            contentType = "image/png",
            fileSize = 10L
        )
        val otherImageUploadCommand = ImageUploadCreateCommand(
            fileId = OTHER_FILE_ID,
            objectKey = "notes/$OTHER_FILE_ID.png",
            contentType = "image/png",
            fileSize = 10L
        )
        imageCommandService.createImageUploads(
            userSeq = SENDER_USER_SEQ,
            commands = listOf(imageUploadCommand, otherImageUploadCommand)
        )
        val imageAttachCommand = ImageAttachCommand(
            imageType = GUEST_NOTE,
            targetSeq = sent.guestNoteSeq,
            fileIds = listOf(FILE_ID)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = imageAttachCommand
        )
        val otherImageAttachCommand = ImageAttachCommand(
            imageType = GUEST_NOTE,
            targetSeq = remaining.guestNoteSeq,
            fileIds = listOf(OTHER_FILE_ID)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = otherImageAttachCommand
        )

        delete(guestNoteSeq = sent.guestNoteSeq)

        val deletedNoteImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = sent.guestNoteSeq
        )
        val remainingNoteImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = remaining.guestNoteSeq
        )
        assertAll(
            { assertTrue(deletedNoteImages.isEmpty()) },
            { assertEquals(listOf(OTHER_FILE_ID), remainingNoteImages.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 쪽지와 같은 임시 저장 식별자로 다시 보내면 새 링크로 쪽지를 생성한다.")
    fun sameDraftSendAfterDeleteTest() {
        val sent = sendGuestNote(draftId = DRAFT_ID)
        delete(guestNoteSeq = sent.guestNoteSeq)

        val resent = sendGuestNote(draftId = DRAFT_ID)

        assertAll(
            { assertNotEquals(sent.linkToken, resent.linkToken) },
            { assertEquals(listOf(resent.guestNoteSeq), guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(sent.guestNoteSeq, resent.guestNoteSeq))) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 보낸 쪽지를 삭제하면 GUEST_NOTE_NOT_FOUND 예외가 발생하고 쪽지를 유지한다.")
    fun otherSenderGuestNoteDeleteTest() {
        val sent = sendGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            delete(
                guestNoteSeq = sent.guestNoteSeq,
                userSeq = RECIPIENT_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(1, guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(sent.guestNoteSeq)).size) }
        )
    }

    @Test
    @DisplayName(value = "없는 쪽지를 삭제하면 GUEST_NOTE_NOT_FOUND 예외가 발생한다.")
    fun unknownGuestNoteDeleteTest() {
        val exception = assertThrows<GuestNoteTypeException> {
            delete(guestNoteSeq = UNKNOWN_GUEST_NOTE_SEQ)
        }

        assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 사람이 답장하기를 한 쪽지를 삭제하면 GUEST_NOTE_ALREADY_ACCEPTED 예외가 발생하고 받은 쪽지와 사진을 유지한다.")
    fun acceptedGuestNoteDeleteTest() {
        val sent = sendGuestNote()
        val imageUploadCommand = ImageUploadCreateCommand(
            fileId = FILE_ID,
            objectKey = "notes/$FILE_ID.png",
            contentType = "image/png",
            fileSize = 10L
        )
        imageCommandService.createImageUploads(
            userSeq = SENDER_USER_SEQ,
            commands = listOf(imageUploadCommand)
        )
        val imageAttachCommand = ImageAttachCommand(
            imageType = GUEST_NOTE,
            targetSeq = sent.guestNoteSeq,
            fileIds = listOf(FILE_ID)
        )
        imageCommandService.attachImages(
            userSeq = SENDER_USER_SEQ,
            command = imageAttachCommand
        )
        accept(linkToken = sent.linkToken)

        val exception = assertThrows<GuestNoteTypeException> {
            delete(guestNoteSeq = sent.guestNoteSeq)
        }

        val note = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = FIRST_PAGE
        ).single()
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = note.noteSeq
        )
        assertAll(
            { assertEquals(GUEST_NOTE_ALREADY_ACCEPTED, exception.codeAndMessage) },
            { assertEquals(1, guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(sent.guestNoteSeq)).size) },
            { assertEquals(listOf(FILE_ID), images.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "삭제와 답장하기를 동시에 하면 하나만 성공하고 쪽지는 삭제되거나 받은 사람에게 이관된다.")
    fun concurrentDeleteAndAcceptTest() {
        val sent = sendGuestNote()

        val results = ConcurrencyExecutor.run<Unit>(
            tasks = listOf(
                { delete(guestNoteSeq = sent.guestNoteSeq) },
                { accept(linkToken = sent.linkToken) }
            )
        )

        val deleted = results[0].isSuccess
        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = FIRST_PAGE
        )
        val failureCode = (results.single { it.isFailure }.exceptionOrNull() as GuestNoteTypeException).codeAndMessage
        assertAll(
            { assertEquals(if (deleted) GUEST_NOTE_NOT_FOUND else GUEST_NOTE_ALREADY_ACCEPTED, failureCode) },
            { assertEquals(if (deleted) 0 else 1, guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = listOf(sent.guestNoteSeq)).size) },
            { assertEquals(if (deleted) 0 else 1, receivedNotes.size) },
            { assertTrue(deleted || results[1].isSuccess) }
        )
    }

    private fun delete(
        guestNoteSeq: Long,
        userSeq: Long = SENDER_USER_SEQ
    ) {
        guestNoteCommandService.deleteSentGuestNote(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            guestNoteSeq = guestNoteSeq
        )
    }

    private fun accept(linkToken: String) {
        val command = GuestNoteAcceptCommand(
            linkToken = linkToken,
            password = null,
            acceptedAt = VIEWED_AT
        )
        guestNoteFacade.acceptGuestNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
    }

    private fun sendGuestNote(draftId: String? = null): GuestNoteSendResultDto {
        val command = GuestNoteSendCommand(
            content = "늘 도와줘서 고마워",
            signature = "지민",
            password = null,
            fileIds = emptyList(),
            sentAt = SENT_AT,
            draftId = draftId
        )
        return guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
    }
}
