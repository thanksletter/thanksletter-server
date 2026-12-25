package com.thanksletter.app.test.guestnote.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptResultDto
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_LOCKED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_SENDER_SELF
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.persistence.GuestNoteOpenQueryRepository
import com.thanksletter.app.core.guestnote.persistence.GuestNoteTransferQueryRepository
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadDto
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.domain.friend.FriendRequestStatus.ACCEPTED
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.LOCK_DURATION
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 비회원 쪽지 답장하기 통합 테스트")
internal class GuestNoteAcceptFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val SENDER_USER_SEQ = 1L
        private const val RECIPIENT_USER_SEQ = 2L
        private const val OTHER_USER_SEQ = 3L
        private const val SENDER_NICKNAME = "지민"
        private const val CONTENT = "늘 도와줘서 고마워"
        private const val SIGNATURE = "지민"
        private const val PASSWORD = "pass1234"
        private const val WRONG_PASSWORD = "wrong1234"
        private const val UNKNOWN_LINK_TOKEN = "zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz"
        private const val CONTENT_TYPE = "image/png"
        private val PHOTO_BYTES = "thanks-letter-photo".toByteArray()
        private val SENT_AT: Instant = Instant.parse("2026-12-19T12:00:00Z")
        private val ACCEPTED_AT: Instant = SENT_AT.plusSeconds(3_600)
        private val FIRST_PAGE = Cursor(
            index = null,
            limit = 20
        )
        private val httpClient: HttpClient = HttpClient.newHttpClient()
    }

    @Autowired
    private lateinit var guestNoteFacade: GuestNoteFacade

    @Autowired
    private lateinit var noteFacade: NoteFacade

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendRequestQueryService: FriendRequestQueryUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var guestNoteOpenQueryRepository: GuestNoteOpenQueryRepository

    @Autowired
    private lateinit var guestNoteTransferQueryRepository: GuestNoteTransferQueryRepository

    @Autowired
    private lateinit var imageQueryService: ImageQueryUseCase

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
    @DisplayName(value = "로그인한 사용자가 링크 토큰과 비밀번호로 답장하기를 하면 새 쪽지 식별자, 보낸 사람 식별자, 보낸 사람 이름을 응답한다.")
    fun guestNoteAcceptSuccessTest() {
        val sent = sendGuestNote()

        val result = accept(linkToken = sent.linkToken)

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(listOf(result.noteSeq), sentNotes.map { it.noteSeq }) },
            { assertEquals(SENDER_USER_SEQ, result.senderUserSeq) },
            { assertEquals(SENDER_NICKNAME, result.senderNickname) }
        )
    }

    @Test
    @DisplayName(value = "답장하기를 하면 보낸 사람이 보내고 로그인한 사용자가 받은 쪽지를 본문과 서명 그대로 생성한다.")
    fun guestNoteAcceptNoteRowTest() {
        val sent = sendGuestNote()

        val result = accept(linkToken = sent.linkToken)

        val note = noteQueryService.findReceivedNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = result.noteSeq,
            now = ACCEPTED_AT
        )
        assertAll(
            { assertEquals(SENDER_USER_SEQ, note.senderUserSeq) },
            { assertEquals(CONTENT, note.content) },
            { assertEquals(SIGNATURE, note.signature) }
        )
    }

    @Test
    @DisplayName(value = "답장하기를 하면 생성한 쪽지의 생성 시각은 비회원 쪽지의 보낸 시각과 같다.")
    fun guestNoteAcceptNoteCreatedAtTest() {
        val sent = sendGuestNote()
        val sentAt = LocalDateTime.ofInstant(SENT_AT, UTC)
        updateGuestNoteCreatedAt(
            guestNoteSeq = sent.guestNoteSeq,
            createdAt = sentAt
        )

        val result = accept(linkToken = sent.linkToken)

        val note = noteQueryService.findReceivedNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = result.noteSeq,
            now = ACCEPTED_AT
        )
        assertEquals(sentAt, note.receivedAt)
    }

    @Test
    @DisplayName(value = "답장하기를 하면 보낸 사람과 로그인한 사용자가 서로 친구가 된다.")
    fun guestNoteAcceptFriendTest() {
        val sent = sendGuestNote()

        accept(linkToken = sent.linkToken)

        assertAll(
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "답장하기를 하면 비회원 쪽지에 받은 사용자, 쪽지 식별자, 받은 시각을 저장한다.")
    fun guestNoteAcceptMarkTest() {
        val sent = sendGuestNote()

        val result = accept(linkToken = sent.linkToken)

        val guestNote = guestNoteTransferQueryRepository.findByGuestNoteSeq(guestNoteSeq = sent.guestNoteSeq)
        val acceptedAt = findGuestNoteAcceptRow(guestNoteSeq = sent.guestNoteSeq)["accepted_at"]
        assertAll(
            { assertEquals(RECIPIENT_USER_SEQ, guestNote?.acceptedUserSeq) },
            { assertEquals(result.noteSeq, guestNote?.acceptedNoteSeq) },
            { assertEquals(LocalDateTime.ofInstant(ACCEPTED_AT, UTC), acceptedAt) }
        )
    }

    @Test
    @DisplayName(value = "사진을 첨부한 비회원 쪽지에 답장하기를 하면 사진을 새 쪽지의 사진으로 옮기고 정렬 순서를 유지한다.")
    fun guestNoteAcceptPhotosMoveTest() {
        val uploads = issueAndPutUploads(count = 2)
        val fileIds = listOf(uploads[1].fileId, uploads[0].fileId)
        val sent = sendGuestNote(fileIds = fileIds)

        val result = accept(linkToken = sent.linkToken)

        val guestNoteImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = sent.guestNoteSeq
        )
        val noteImages = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = NOTE,
            targetSeq = result.noteSeq
        )
        assertAll(
            { assertTrue(guestNoteImages.isEmpty()) },
            { assertEquals(listOf(1, 2), noteImages.map { it.sortOrder }) },
            { assertEquals(fileIds, noteImages.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "답장하기를 한 쪽지는 받은 사용자의 받은 쪽지 목록에 사진 표시와 함께 나타난다.")
    fun guestNoteAcceptReceivedSummariesTest() {
        val uploads = issueAndPutUploads(count = 1)
        val sent = sendGuestNote(fileIds = listOf(uploads[0].fileId))

        val result = accept(linkToken = sent.linkToken)

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = cursor
        )
        assertAll(
            { assertEquals(listOf(result.noteSeq), notes.map { it.noteSeq }) },
            { assertEquals(SENDER_NICKNAME, notes[0].senderNickname) },
            { assertTrue(notes[0].hasPhoto) },
            { assertNull(notes[0].readAt) }
        )
    }

    @Test
    @DisplayName(value = "답장하기를 한 쪽지는 받은 사용자가 상세 조회하면 본문, 서명, 사진을 응답한다.")
    fun guestNoteAcceptReceivedDetailTest() {
        val uploads = issueAndPutUploads(count = 2)
        val fileIds = listOf(uploads[0].fileId, uploads[1].fileId)
        val sent = sendGuestNote(fileIds = fileIds)
        val result = accept(linkToken = sent.linkToken)

        val detail = noteFacade.findReceivedNoteDetail(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = result.noteSeq,
            now = ACCEPTED_AT
        )

        assertAll(
            { assertEquals(CONTENT, detail.note.content) },
            { assertEquals(SIGNATURE, detail.note.signature) },
            { assertEquals(SENDER_NICKNAME, detail.note.senderNickname) },
            { assertEquals(fileIds, detail.photos.map { it.fileId }) },
            { assertTrue(detail.photos.all { it.url.isNotBlank() }) }
        )
    }

    @Test
    @DisplayName(value = "답장하기를 한 뒤에도 링크 토큰과 비밀번호로 열람하면 본문과 사진을 응답한다.")
    fun guestNoteOpenAfterAcceptTest() {
        val uploads = issueAndPutUploads(count = 2)
        val fileIds = listOf(uploads[0].fileId, uploads[1].fileId)
        val sent = sendGuestNote(fileIds = fileIds)
        accept(linkToken = sent.linkToken)

        val command = GuestNoteOpenCommand(
            linkToken = sent.linkToken,
            password = PASSWORD,
            openedAt = ACCEPTED_AT
        )
        val opened = guestNoteFacade.openGuestNote(command = command)

        assertAll(
            { assertEquals(CONTENT, opened.content) },
            { assertEquals(fileIds, opened.photos.map { it.fileId }) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 다시 답장하기를 하면 같은 쪽지 식별자를 응답하고 쪽지와 친구를 중복 생성하지 않는다.")
    fun guestNoteAcceptIdempotentTest() {
        val sent = sendGuestNote()
        val first = accept(linkToken = sent.linkToken)

        val second = accept(linkToken = sent.linkToken)

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(first, second) },
            { assertEquals(1, sentNotes.size) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 답장하기를 한 뒤 보낸 사람이 탈퇴했어도 같은 쪽지 식별자를 응답하고 보낸 사람 이름은 null 이다.")
    fun guestNoteAcceptIdempotentWithdrawnSenderTest() {
        val sent = sendGuestNote()
        val first = accept(linkToken = sent.linkToken)
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ))

        val second = accept(linkToken = sent.linkToken)

        assertAll(
            { assertEquals(first.noteSeq, second.noteSeq) },
            { assertNull(second.senderNickname) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 이미 받은 쪽지에 답장하기를 하면 GUEST_NOTE_ALREADY_ACCEPTED 예외가 발생하고 쪽지와 친구를 생성하지 않는다.")
    fun alreadyAcceptedByOtherUserRejectionTest() {
        val sent = sendGuestNote()
        accept(linkToken = sent.linkToken)

        val exception = assertThrows<GuestNoteTypeException> {
            accept(
                linkToken = sent.linkToken,
                userSeq = OTHER_USER_SEQ
            )
        }

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(GUEST_NOTE_ALREADY_ACCEPTED, exception.codeAndMessage) },
            { assertEquals(1, sentNotes.size) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 자기 쪽지에 답장하기를 하면 GUEST_NOTE_SENDER_SELF 예외가 발생하고 비회원 쪽지를 받은 상태로 바꾸지 않는다.")
    fun senderSelfAcceptRejectionTest() {
        val sent = sendGuestNote()

        val exception = assertThrows<GuestNoteTypeException> {
            accept(
                linkToken = sent.linkToken,
                userSeq = SENDER_USER_SEQ
            )
        }

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(GUEST_NOTE_SENDER_SELF, exception.codeAndMessage) },
            { assertTrue(sentNotes.isEmpty()) },
            { assertNull(guestNoteTransferQueryRepository.findByGuestNoteSeq(guestNoteSeq = sent.guestNoteSeq)?.acceptedUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "이미 친구이면 친구 행을 중복 생성하지 않고 쪽지를 받는다.")
    fun guestNoteAcceptAlreadyFriendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val sent = sendGuestNote()

        val result = accept(linkToken = sent.linkToken)

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(listOf(result.noteSeq), sentNotes.map { it.noteSeq }) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "친구를 삭제한 사이이면 다시 친구가 되고 쪽지를 받는다.")
    fun guestNoteAcceptDeletedFriendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            targetUserSeq = RECIPIENT_USER_SEQ
        )
        val command = FriendDeleteCommand(
            friendUserSeq = RECIPIENT_USER_SEQ,
            deletedAt = SENT_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val sent = sendGuestNote()

        accept(linkToken = sent.linkToken)

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) },
            { assertEquals(1, sentNotes.size) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람에게 보낸 친구 요청이 대기 중이면 수락 처리하고 친구가 된다.")
    fun guestNoteAcceptPendingRequestFromRecipientTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = SENDER_USER_SEQ,
            requestedAt = SENT_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )
        val sent = sendGuestNote()

        accept(linkToken = sent.linkToken)

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = RECIPIENT_USER_SEQ, receiverUserSeq = SENDER_USER_SEQ)?.status) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) },
            { assertEquals(1, sentNotes.size) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 받는 사람에게 보낸 친구 요청이 대기 중이면 수락 처리하고 친구가 된다.")
    fun guestNoteAcceptPendingRequestFromSenderTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECIPIENT_USER_SEQ,
            requestedAt = SENT_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )
        val sent = sendGuestNote()

        accept(linkToken = sent.linkToken)

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = SENDER_USER_SEQ, receiverUserSeq = RECIPIENT_USER_SEQ)?.status) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) },
            { assertEquals(1, sentNotes.size) }
        )
    }

    @Test
    @DisplayName(value = "받는 사람이 보낸 사람을 차단했으면 CommonException 예외가 발생하고 쪽지를 받지 않는다.")
    fun recipientBlockedSenderRejectionTest() {
        val uploads = issueAndPutUploads(count = 1)
        val sent = sendGuestNote(fileIds = listOf(uploads[0].fileId))
        val command = UserBlockCreateCommand(blockedUserSeq = SENDER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            command = command
        )

        val exception = assertThrows<CommonException> {
            accept(linkToken = sent.linkToken)
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNotMigrated(guestNoteSeq = sent.guestNoteSeq) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 받는 사람을 차단했으면 FRIEND_INVITATION_NOT_FOUND 예외가 발생하고 쪽지를 받지 않는다.")
    fun senderBlockedRecipientRejectionTest() {
        val uploads = issueAndPutUploads(count = 1)
        val sent = sendGuestNote(fileIds = listOf(uploads[0].fileId))
        val command = UserBlockCreateCommand(blockedUserSeq = RECIPIENT_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<FriendTypeException> {
            accept(linkToken = sent.linkToken)
        }

        assertAll(
            { assertEquals(FRIEND_INVITATION_NOT_FOUND, exception.codeAndMessage) },
            { assertNotMigrated(guestNoteSeq = sent.guestNoteSeq) }
        )
    }

    @Test
    @DisplayName(value = "보낸 사람이 탈퇴했으면 FRIEND_INVITATION_NOT_FOUND 예외가 발생하고 쪽지를 받지 않는다.")
    fun withdrawnSenderAcceptRejectionTest() {
        val uploads = issueAndPutUploads(count = 1)
        val sent = sendGuestNote(fileIds = listOf(uploads[0].fileId))
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ))

        val exception = assertThrows<FriendTypeException> {
            accept(linkToken = sent.linkToken)
        }

        assertAll(
            { assertEquals(FRIEND_INVITATION_NOT_FOUND, exception.codeAndMessage) },
            { assertNotMigrated(guestNoteSeq = sent.guestNoteSeq) }
        )
    }

    @Test
    @DisplayName(value = "없는 링크 토큰으로 답장하기를 하면 GUEST_NOTE_NOT_FOUND 예외가 발생한다.")
    fun unknownLinkTokenAcceptRejectionTest() {
        sendGuestNote()

        val code = acceptAndFindCode(linkToken = UNKNOWN_LINK_TOKEN)

        assertEquals(GUEST_NOTE_NOT_FOUND, code)
    }

    @Test
    @DisplayName(value = "만료 시각이 되면 비밀번호가 맞아도 GUEST_NOTE_EXPIRED 예외가 발생하고 쪽지를 받지 않는다.")
    fun expiredGuestNoteAcceptRejectionTest() {
        val sent = sendGuestNote()

        val code = acceptAndFindCode(
            linkToken = sent.linkToken,
            acceptedAt = sent.expiresAt
        )

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(GUEST_NOTE_EXPIRED, code) },
            { assertTrue(sentNotes.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 틀리면 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 틀린 횟수를 저장하며 쪽지를 받지 않는다.")
    fun wrongPasswordAcceptRejectionTest() {
        val sent = sendGuestNote()

        val code = acceptAndFindCode(
            linkToken = sent.linkToken,
            password = WRONG_PASSWORD
        )

        val guestNote = guestNoteOpenQueryRepository.findByLinkToken(linkToken = sent.linkToken)
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, code) },
            { assertEquals(1, guestNote?.failedAttemptCount) },
            { assertNull(guestNote?.lockedUntil) },
            { assertTrue(sentNotes.isEmpty()) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호를 5번 틀리면 5번째까지 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 30분 동안 잠그며 그다음 요청은 GUEST_NOTE_LOCKED 예외가 발생한다.")
    fun wrongPasswordAcceptLockTest() {
        val sent = sendGuestNote()

        val codes = (1..MAX_FAILED_ATTEMPTS).map {
            acceptAndFindCode(
                linkToken = sent.linkToken,
                password = WRONG_PASSWORD
            )
        }
        val lockedCode = acceptAndFindCode(linkToken = sent.linkToken)

        val guestNote = guestNoteOpenQueryRepository.findByLinkToken(linkToken = sent.linkToken)
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(List(MAX_FAILED_ATTEMPTS) { GUEST_NOTE_PASSWORD_MISMATCH }, codes) },
            { assertEquals(GUEST_NOTE_LOCKED, lockedCode) },
            { assertEquals(0, guestNote?.failedAttemptCount) },
            { assertEquals(LocalDateTime.ofInstant(ACCEPTED_AT.plus(LOCK_DURATION), UTC), guestNote?.lockedUntil) },
            { assertTrue(sentNotes.isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 맞으면 0이 아닌 틀린 횟수를 0으로 초기화한다.")
    fun guestNoteAcceptResetsFailedAttemptCountTest() {
        val sent = sendGuestNote()
        repeat(times = MAX_FAILED_ATTEMPTS - 1) {
            acceptAndFindCode(
                linkToken = sent.linkToken,
                password = WRONG_PASSWORD
            )
        }

        accept(linkToken = sent.linkToken)

        assertEquals(0, guestNoteOpenQueryRepository.findByLinkToken(linkToken = sent.linkToken)?.failedAttemptCount)
    }

    @Test
    @DisplayName(value = "두 사용자가 동시에 답장하기를 하면 한 명만 쪽지를 받고 다른 한 명은 GUEST_NOTE_ALREADY_ACCEPTED 예외가 발생한다.")
    fun concurrentAcceptByDifferentUsersTest() {
        val sent = sendGuestNote()

        val results = ConcurrencyExecutor.run(
            tasks = listOf(RECIPIENT_USER_SEQ, OTHER_USER_SEQ).map { userSeq ->
                {
                    accept(
                        linkToken = sent.linkToken,
                        userSeq = userSeq
                    )
                }
            }
        )

        val winnerUserSeq = guestNoteTransferQueryRepository.findByGuestNoteSeq(guestNoteSeq = sent.guestNoteSeq)?.acceptedUserSeq
        val failureCodes = results.mapNotNull { (it.exceptionOrNull() as? GuestNoteTypeException)?.codeAndMessage }
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertEquals(listOf(GUEST_NOTE_ALREADY_ACCEPTED), failureCodes) },
            { assertEquals(listOf(winnerUserSeq), sentNotes.map { it.recipientUserSeq }) },
            { assertEquals(1, listOf(RECIPIENT_USER_SEQ, OTHER_USER_SEQ).count { friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = it) }) }
        )
    }

    @Test
    @DisplayName(value = "같은 사용자가 동시에 답장하기를 해도 쪽지와 친구를 한 번만 생성하고 같은 쪽지 식별자를 응답한다.")
    fun concurrentAcceptBySameUserTest() {
        val sent = sendGuestNote()

        val results = ConcurrencyExecutor.run(
            tasks = List(size = 3) {
                { accept(linkToken = sent.linkToken) }
            }
        )

        val noteSeqs = results.mapNotNull { it.getOrNull()?.noteSeq }.toSet()
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(3, results.count { it.isSuccess }) },
            { assertEquals(setOf(sentNotes.single().noteSeq), noteSeqs) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 없는 쪽지에 비밀번호 없이 답장하기를 하면 쪽지를 이관한다.")
    fun guestNoteWithoutPasswordAcceptTest() {
        val sent = sendGuestNote(password = null)

        val result = accept(
            linkToken = sent.linkToken,
            password = null
        )

        val note = noteQueryService.findReceivedNoteDetailByNoteSeq(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            noteSeq = result.noteSeq,
            now = ACCEPTED_AT
        )
        assertAll(
            { assertEquals(CONTENT, note.content) },
            { assertEquals(RECIPIENT_USER_SEQ, guestNoteTransferQueryRepository.findByGuestNoteSeq(guestNoteSeq = sent.guestNoteSeq)?.acceptedUserSeq) }
        )
    }

    @Test
    @DisplayName(value = "비밀번호가 없는 쪽지에 임의의 비밀번호로 답장하기를 하면 쪽지를 이관한다.")
    fun guestNoteWithoutPasswordAcceptWithPasswordTest() {
        val sent = sendGuestNote(password = null)

        val result = accept(
            linkToken = sent.linkToken,
            password = WRONG_PASSWORD
        )

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertEquals(sentNotes.single().noteSeq, result.noteSeq)
    }

    @Test
    @DisplayName(value = "비밀번호가 있는 쪽지에 비밀번호 없이 답장하기를 하면 GUEST_NOTE_PASSWORD_MISMATCH 예외가 발생하고 실패 횟수는 늘지 않는다.")
    fun missingPasswordAcceptRejectionTest() {
        val sent = sendGuestNote()

        val code = acceptAndFindCode(
            linkToken = sent.linkToken,
            password = null
        )

        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        assertAll(
            { assertEquals(GUEST_NOTE_PASSWORD_MISMATCH, code) },
            { assertEquals(0, guestNoteOpenQueryRepository.findByLinkToken(linkToken = sent.linkToken)?.failedAttemptCount) },
            { assertTrue(sentNotes.isEmpty()) }
        )
    }

    private fun assertNotMigrated(guestNoteSeq: Long) {
        val guestNote = guestNoteTransferQueryRepository.findByGuestNoteSeq(guestNoteSeq = guestNoteSeq)
        val sentNotes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            cursor = FIRST_PAGE
        )
        val receivedNotes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECIPIENT_USER_SEQ),
            cursor = FIRST_PAGE
        )
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = guestNoteSeq
        )
        assertAll(
            { assertTrue(sentNotes.isEmpty()) },
            { assertTrue(receivedNotes.isEmpty()) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = SENDER_USER_SEQ, target = RECIPIENT_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECIPIENT_USER_SEQ, target = SENDER_USER_SEQ)) },
            { assertNotNull(guestNote) },
            { assertNull(guestNote?.acceptedUserSeq) },
            { assertNull(guestNote?.acceptedNoteSeq) },
            { assertEquals(1, images.size) }
        )
    }

    private fun acceptAndFindCode(
        linkToken: String,
        password: String? = PASSWORD,
        acceptedAt: Instant = ACCEPTED_AT
    ): GuestNoteCodeAndMessage {
        val exception = assertThrows<GuestNoteTypeException> {
            accept(
                linkToken = linkToken,
                password = password,
                acceptedAt = acceptedAt
            )
        }
        return exception.codeAndMessage as GuestNoteCodeAndMessage
    }

    private fun accept(
        linkToken: String,
        userSeq: Long = RECIPIENT_USER_SEQ,
        password: String? = PASSWORD,
        acceptedAt: Instant = ACCEPTED_AT
    ): GuestNoteAcceptResultDto {
        val command = GuestNoteAcceptCommand(
            linkToken = linkToken,
            password = password,
            acceptedAt = acceptedAt
        )
        return guestNoteFacade.acceptGuestNote(
            tlUser = createThanksLetterUser(userSeq = userSeq),
            command = command
        )
    }

    private fun sendGuestNote(
        fileIds: List<String> = emptyList(),
        password: String? = PASSWORD
    ): GuestNoteSendResultDto {
        val command = GuestNoteSendCommand(
            content = CONTENT,
            signature = SIGNATURE,
            password = password,
            fileIds = fileIds,
            sentAt = SENT_AT
        )
        return guestNoteFacade.sendGuestNote(
            tlUser = createThanksLetterUser(userSeq = SENDER_USER_SEQ),
            command = command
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
