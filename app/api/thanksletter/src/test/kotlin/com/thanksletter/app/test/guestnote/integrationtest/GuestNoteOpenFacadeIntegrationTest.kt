package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_LOCKED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.note.application.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.NotePhotoUploadDto
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.LOCK_DURATION
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.MAX_FAILED_ATTEMPTS
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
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

@DisplayName(value = "[IntegrationTest] 비회원 쪽지 열람 통합 테스트")
internal class GuestNoteOpenFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val SENDER_NICKNAME = "지민"
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
        private const val PASSWORD = "pass1234"
        private const val WRONG_PASSWORD = "wrong1234"
        private const val UNKNOWN_LINK_TOKEN = "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz"
        private const val CONTENT_TYPE = "image/png"
        private const val CONCURRENT_ATTEMPT_COUNT = 20
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val OPENED_AT: Instant = SENT_AT.plusSeconds(3_600)
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var noteFacade: NoteFacade

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = SENDER_USER_SEQ,
            nickname = SENDER_NICKNAME
        )
    }

    @Test
    @DisplayName(value = "링크 토큰과 비밀번호가 맞으면 본문, 서명, 보낸 사람 이름, 보낸 시각, 만료 시각을 응답한다.")
    fun guestNoteOpenSuccessTest() {
        val sent = sendGuestNote()
        updateGuestNoteCreatedAt(
            guestNoteSeq = sent.guestNoteSeq,
            createdAt = LocalDateTime.ofInstant(SENT_AT, UTC)
        )

        val result = guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        )

        assertAll(
            { assertEquals(CONTENT, result.content) },
            { assertEquals(SIGNATURE, result.signature) },
            { assertEquals(SENDER_NICKNAME, result.senderNickname) },
            { assertEquals(SENT_AT, result.sentAt) },
            { assertEquals(GuestNoteLinkPolicy.calculateExpiresAt(now = SENT_AT), result.expiresAt) },
            { assertTrue(result.photos.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 맞으면 몇 번이든 계속 열람할 수 있다.")
    fun guestNoteOpenRepeatTest() {
        val sent = sendGuestNote()

        val results = (1..3).map {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = sent.linkToken,
                    openedAt = OPENED_AT
                )
            )
        }

        assertEquals(listOf(CONTENT, CONTENT, CONTENT), results.map { it.content })
    }

    @Test
    @DisplayName(value = "사진을 첨부한 비회원 쪽지를 열람하면 보낸 순서대로 사진 파일 식별자와 열람 주소를 응답한다.")
    fun guestNoteOpenPhotosTest() {
        val uploads = issueAndPutUploads(count = 2)
        val fileIds = listOf(uploads[1].fileId, uploads[0].fileId)
        val sent = sendGuestNote(fileIds = fileIds)

        val result = guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        )

        assertAll(
            { assertEquals(fileIds, result.photos.map { it.fileId }) },
            { assertTrue(result.photos.all { it.url.isNotBlank() }) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 탈퇴했어도 열람할 수 있고 보낸 사람 이름은 null 이다.")
    fun withdrawnSenderGuestNoteOpenTest() {
        val sent = sendGuestNote()
        updateUserDeleted(userSeq = SENDER_USER_SEQ)

        val result = guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        )

        assertAll(
            { assertNull(result.senderNickname) },
            { assertEquals(CONTENT, result.content) }
        )
    }

    @Test
    @DisplayName(value = "없는 링크 토큰으로 열람하면 GUEST_NOTE_NOT_FOUND 예외가 발생한다.")
    fun unknownLinkTokenOpenRejectionTest() {
        sendGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = UNKNOWN_LINK_TOKEN,
                    openedAt = OPENED_AT
                )
            )
        }

        assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제된 비회원 쪽지를 열람하면 GUEST_NOTE_NOT_FOUND 예외가 발생한다.")
    fun deletedGuestNoteOpenRejectionTest() {
        val sent = sendGuestNote()
        updateGuestNoteDeleted(guestNoteSeq = sent.guestNoteSeq)

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = sent.linkToken,
                    openedAt = OPENED_AT
                )
            )
        }

        assertEquals(GUEST_NOTE_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "만료 시각 1초 전에는 열람할 수 있다.")
    fun openBeforeExpiresAtTest() {
        val sent = sendGuestNote()

        val result = guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                openedAt = sent.expiresAt.minusSeconds(1)
            )
        )

        assertEquals(CONTENT, result.content)
    }

    @Test
    @DisplayName(value = "만료 시각이 되면 비밀번호가 맞아도 GUEST_NOTE_EXPIRED 예외가 발생한다.")
    fun expiredGuestNoteOpenRejectionTest() {
        val sent = sendGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = sent.linkToken,
                    openedAt = sent.expiresAt
                )
            )
        }

        assertEquals(GUEST_NOTE_EXPIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "만료된 비회원 쪽지는 비밀번호가 틀려도 GUEST_NOTE_EXPIRED 예외가 발생하고 틀린 횟수를 올리지 않는다.")
    fun expiredGuestNoteWrongPasswordTest() {
        val sent = sendGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = sent.linkToken,
                    password = WRONG_PASSWORD,
                    openedAt = sent.expiresAt.plusSeconds(1)
                )
            )
        }

        assertAll(
            { assertEquals(GUEST_NOTE_EXPIRED, exception.codeAndMessage) },
            { assertEquals(0, findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)["failed_attempt_count"]) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 틀리면 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 틀린 횟수를 저장한다.")
    fun wrongPasswordRecordTest() {
        val sent = sendGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = sent.linkToken,
                    password = WRONG_PASSWORD,
                    openedAt = OPENED_AT
                )
            )
        }

        val lockRow = findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)
        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, exception.codeAndMessage) },
            { assertEquals(1, lockRow["failed_attempt_count"]) },
            { assertNull(lockRow["locked_until"]) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 5번 틀리면 5번째까지 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 30분 동안 잠그며 틀린 횟수를 0으로 초기화한다.")
    fun fifthWrongPasswordLockTest() {
        val sent = sendGuestNote()

        val codes = (1..MAX_FAILED_ATTEMPTS).map {
            openWithWrongPasswordAndFindCode(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        }

        val lockRow = findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)
        val expectedLockedUntil = LocalDateTime.ofInstant(OPENED_AT.plus(LOCK_DURATION), UTC)
        assertAll(
            { assertEquals(List(MAX_FAILED_ATTEMPTS) { GUEST_NOTE_PASSWORD_MISMATCH }, codes) },
            { assertEquals(0, lockRow["failed_attempt_count"]) },
            { assertEquals(expectedLockedUntil, lockRow["locked_until"]) }
        )
    }

    @Test
    @DisplayName(value = "잠긴 비회원 쪽지는 30분 안에 비밀번호가 맞아도 GUEST_NOTE_LOCKED 예외가 발생한다.")
    fun lockedGuestNoteOpenRejectionTest() {
        val sent = sendLockedGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = sent.linkToken,
                    openedAt = OPENED_AT.plus(LOCK_DURATION).minusSeconds(1)
                )
            )
        }

        assertEquals(GUEST_NOTE_LOCKED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "잠긴 비회원 쪽지에 틀린 비밀번호로 열람해도 GUEST_NOTE_LOCKED 예외가 발생하고 틀린 횟수를 올리지 않는다.")
    fun lockedGuestNoteWrongPasswordTest() {
        val sent = sendLockedGuestNote()

        val code = openWithWrongPasswordAndFindCode(
            linkToken = sent.linkToken,
            openedAt = OPENED_AT.plusSeconds(60)
        )

        assertAll(
            { assertEquals(GUEST_NOTE_LOCKED, code) },
            { assertEquals(0, findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)["failed_attempt_count"]) }
        )
    }

    @Test
    @DisplayName(value = "잠근 지 30분이 지나면 비밀번호가 맞을 때 열람할 수 있고 틀린 횟수는 0이다.")
    fun openAfterLockDurationTest() {
        val sent = sendLockedGuestNote()

        val result = guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT.plus(LOCK_DURATION)
            )
        )

        assertAll(
            { assertEquals(CONTENT, result.content) },
            { assertEquals(0, findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)["failed_attempt_count"]) }
        )
    }

    @Test
    @DisplayName(value = "잠근 지 30분이 지난 뒤 비밀번호를 틀리면 틀린 횟수를 1부터 다시 센다.")
    fun wrongPasswordAfterLockDurationTest() {
        val sent = sendLockedGuestNote()

        val code = openWithWrongPasswordAndFindCode(
            linkToken = sent.linkToken,
            openedAt = OPENED_AT.plus(LOCK_DURATION)
        )

        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, code) },
            { assertEquals(1, findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)["failed_attempt_count"]) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 맞으면 0이 아닌 틀린 횟수를 0으로 초기화한다.")
    fun successResetsFailedAttemptCountTest() {
        val sent = sendGuestNote()
        updateGuestNoteFailedAttemptCount(
            guestNoteSeq = sent.guestNoteSeq,
            failedAttemptCount = MAX_FAILED_ATTEMPTS - 1
        )

        guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        )

        assertEquals(0, findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)["failed_attempt_count"])
    }

    @Test
    @DisplayName(value = "틀린 횟수를 초기화한 뒤에는 다시 5번 틀려야 잠긴다.")
    fun lockAfterResetTest() {
        val sent = sendGuestNote()
        repeat(times = MAX_FAILED_ATTEMPTS - 1) {
            openWithWrongPasswordAndFindCode(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        }
        guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        )

        val codes = (1..MAX_FAILED_ATTEMPTS).map {
            openWithWrongPasswordAndFindCode(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        }

        val lockRow = findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)
        assertAll(
            { assertEquals(List(MAX_FAILED_ATTEMPTS) { GUEST_NOTE_PASSWORD_MISMATCH }, codes) },
            { assertEquals(LocalDateTime.ofInstant(OPENED_AT.plus(LOCK_DURATION), UTC), lockRow["locked_until"]) }
        )
    }

    @Test
    @DisplayName(value = "비회원 쪽지 하나를 동시에 틀린 비밀번호로 열람해도 GUEST_NOTE_PASSWORD_MISMATCH 예외는 5번을 넘지 않고 나머지는 GUEST_NOTE_LOCKED 예외가 발생한다.")
    fun concurrentWrongPasswordLockTest() {
        val sent = sendGuestNote()

        val results = ConcurrencyExecutor.run(
            tasks = List(CONCURRENT_ATTEMPT_COUNT) {
                {
                    guestNoteFacade.openGuestNote(
                        command = createOpenCommand(
                            linkToken = sent.linkToken,
                            password = WRONG_PASSWORD,
                            openedAt = OPENED_AT
                        )
                    )
                }
            }
        )

        val codes = results.map { (it.exceptionOrNull() as? GuestNoteTypeException)?.codeAndMessage }
        val lockRow = findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)
        assertAll(
            { assertEquals(MAX_FAILED_ATTEMPTS, codes.count { it == GUEST_NOTE_PASSWORD_MISMATCH }) },
            { assertEquals(CONCURRENT_ATTEMPT_COUNT - MAX_FAILED_ATTEMPTS, codes.count { it == GUEST_NOTE_LOCKED }) },
            { assertEquals(0, lockRow["failed_attempt_count"]) },
            { assertEquals(LocalDateTime.ofInstant(OPENED_AT.plus(LOCK_DURATION), UTC), lockRow["locked_until"]) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 없는 쪽지를 비밀번호 없이 열람하면 본문을 응답한다.")
    fun guestNoteWithoutPasswordOpenTest() {
        val sent = sendGuestNote(password = null)

        val result = guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                password = null,
                openedAt = OPENED_AT
            )
        )

        assertEquals(CONTENT, result.content)
    }

    @Test
    @DisplayName(value = "비밀번호가 없는 쪽지를 임의의 비밀번호로 열람하면 본문을 응답한다.")
    fun guestNoteWithoutPasswordOpenWithPasswordTest() {
        val sent = sendGuestNote(password = null)

        val result = guestNoteFacade.openGuestNote(
            command = createOpenCommand(
                linkToken = sent.linkToken,
                password = WRONG_PASSWORD,
                openedAt = OPENED_AT
            )
        )

        assertAll(
            { assertEquals(CONTENT, result.content) },
            { assertEquals(0, findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)["failed_attempt_count"]) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 있는 쪽지를 비밀번호 없이 열람하면 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 실패 횟수는 늘지 않는다.")
    fun missingPasswordOpenRejectionTest() {
        val sent = sendGuestNote()

        val codes = (1..MAX_FAILED_ATTEMPTS).map {
            assertThrows<GuestNoteTypeException> {
                guestNoteFacade.openGuestNote(
                    command = createOpenCommand(
                        linkToken = sent.linkToken,
                        password = null,
                        openedAt = OPENED_AT
                    )
                )
            }.codeAndMessage
        }

        val lockRow = findGuestNoteLockRow(guestNoteSeq = sent.guestNoteSeq)
        assertAll(
            { assertEquals(List(MAX_FAILED_ATTEMPTS) { GUEST_NOTE_PASSWORD_MISMATCH }, codes) },
            { assertEquals(0, lockRow["failed_attempt_count"]) },
            { assertNull(lockRow["locked_until"]) }
        )
    }

    private fun sendLockedGuestNote(): GuestNoteSendResultDto {
        val sent = sendGuestNote()
        repeat(times = MAX_FAILED_ATTEMPTS) {
            openWithWrongPasswordAndFindCode(
                linkToken = sent.linkToken,
                openedAt = OPENED_AT
            )
        }
        return sent
    }

    private fun openWithWrongPasswordAndFindCode(
        linkToken: String,
        openedAt: Instant
    ): GuestNoteCodeAndMessage {
        val exception = assertThrows<GuestNoteTypeException> {
            guestNoteFacade.openGuestNote(
                command = createOpenCommand(
                    linkToken = linkToken,
                    password = WRONG_PASSWORD,
                    openedAt = openedAt
                )
            )
        }
        return exception.codeAndMessage as GuestNoteCodeAndMessage
    }

    private fun sendGuestNote(
        fileIds: List<String> = emptyList(),
        password: String? = PASSWORD
    ): GuestNoteSendResultDto {
        return guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = GuestNoteSendCommand(
                content = CONTENT,
                signature = SIGNATURE,
                password = password,
                fileIds = fileIds,
                sentAt = SENT_AT
            )
        )
    }

    private fun createOpenCommand(
        linkToken: String,
        openedAt: Instant,
        password: String? = PASSWORD
    ): GuestNoteOpenCommand {
        return GuestNoteOpenCommand(
            linkToken = linkToken,
            password = password,
            openedAt = openedAt
        )
    }

    private fun issueAndPutUploads(count: Int): List<NotePhotoUploadDto> {
        val uploads = noteFacade.issueNotePhotoUploads(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            commands = (1..count).map {
                NotePhotoUploadCommand(
                    contentType = CONTENT_TYPE,
                    fileSize = PHOTO_BYTES.size.toLong()
                )
            },
            issuedAt = SENT_AT
        )
        uploads.forEach { putPhoto(uploadUrl = it.uploadUrl) }
        return uploads
    }

    private fun putPhoto(uploadUrl: String): Int {
        val request = HttpRequest.newBuilder(URI.create(uploadUrl))
            .header("Content-Type", CONTENT_TYPE)
            .header("If-None-Match", "*")
            .PUT(BodyPublishers.ofByteArray(PHOTO_BYTES))
            .build()
        return httpClient.send(request, BodyHandlers.discarding()).statusCode()
    }
}
