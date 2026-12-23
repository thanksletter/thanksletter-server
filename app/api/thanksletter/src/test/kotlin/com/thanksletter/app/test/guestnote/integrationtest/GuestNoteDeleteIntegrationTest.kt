package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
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
        private const val GUEST_NOTE_IMAGE_TYPE = "GUEST_NOTE"
        private const val NOTE_IMAGE_TYPE = "NOTE"
        private const val DRAFT_ID = "615d7027-7dc2-49b7-a952-9e341fb39337"
        private const val FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6b"
        private const val OTHER_FILE_ID = "0193a1b2-c3d4-7e5f-8a6b-1c2d3e4f5a6c"
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val VIEWED_AT: Instant = SENT_AT.plusSeconds(3_600)
    }

    @Autowired
    private lateinit var guestNoteCommandService: GuestNoteCommandUseCase

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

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

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = GuestNoteOpenCommand(
                    linkToken = sent.linkToken,
                    password = null,
                    openedAt = VIEWED_AT
                )
            )
        }
        assertAll(
            { assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(listOf(remaining.guestNoteSeq), findGuestNoteRows().map { it["seq"] }) }
        )
    }

    @Test
    @DisplayName(value = "사진을 첨부한 쪽지를 삭제하면 그 쪽지의 사진 연결만 해제한다.")
    fun sentGuestNotePhotosDeleteTest() {
        val sent = sendGuestNote()
        val remaining = sendGuestNote()
        insertImage(
            imageType = GUEST_NOTE_IMAGE_TYPE,
            targetSeq = sent.guestNoteSeq,
            fileId = FILE_ID
        )
        insertImage(
            imageType = GUEST_NOTE_IMAGE_TYPE,
            targetSeq = remaining.guestNoteSeq,
            fileId = OTHER_FILE_ID
        )

        delete(guestNoteSeq = sent.guestNoteSeq)

        assertEquals(listOf(OTHER_FILE_ID), findImageRows().map { it["file_id"] })
    }

    @Test
    @DisplayName(value = "삭제한 쪽지와 같은 임시 저장 식별자로 다시 보내면 새 링크로 쪽지를 생성한다.")
    fun sameDraftSendAfterDeleteTest() {
        val sent = sendGuestNote(draftId = DRAFT_ID)
        delete(guestNoteSeq = sent.guestNoteSeq)

        val resent = sendGuestNote(draftId = DRAFT_ID)

        assertAll(
            { assertNotEquals(sent.linkToken, resent.linkToken) },
            { assertEquals(listOf(resent.guestNoteSeq), findGuestNoteRows().map { it["seq"] }) }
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
            { assertEquals(1, findGuestNoteRows().size) }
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
        insertImage(
            imageType = GUEST_NOTE_IMAGE_TYPE,
            targetSeq = sent.guestNoteSeq,
            fileId = FILE_ID
        )
        accept(linkToken = sent.linkToken)

        val exception = assertThrows<GuestNoteTypeException> {
            delete(guestNoteSeq = sent.guestNoteSeq)
        }

        assertAll(
            { assertEquals(GUEST_NOTE_ALREADY_ACCEPTED, exception.codeAndMessage) },
            { assertEquals(1, findGuestNoteRows().size) },
            { assertEquals(1, findNoteRows().size) },
            { assertEquals(listOf(NOTE_IMAGE_TYPE), findImageRows().map { it["image_type"] }) }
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
        val failureCode = (results.single { it.isFailure }.exceptionOrNull() as GuestNoteTypeException).codeAndMessage
        assertAll(
            { assertEquals(if (deleted) GUEST_NOTE_NOT_FOUND else GUEST_NOTE_ALREADY_ACCEPTED, failureCode) },
            { assertEquals(if (deleted) 0 else 1, findGuestNoteRows().size) },
            { assertEquals(if (deleted) 0 else 1, findNoteRows().size) },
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
        guestNoteFacade.acceptGuestNote(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = GuestNoteAcceptCommand(
                linkToken = linkToken,
                password = null,
                acceptedAt = VIEWED_AT
            )
        )
    }

    private fun sendGuestNote(draftId: String? = null): GuestNoteSendResultDto {
        return guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = GuestNoteSendCommand(
                content = "늘 도와줘서 고마워",
                signature = "지민",
                password = null,
                fileIds = emptyList(),
                sentAt = SENT_AT,
                draftId = draftId
            )
        )
    }
}
