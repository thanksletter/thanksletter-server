package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.notification.application.dto.command.NotificationCreateCommand
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.TokenIssueCommand
import com.thanksletter.app.core.user.application.dto.command.UserStatusMessageUpdateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.social.SocialProvider.KAKAO
import com.thanksletter.storage.rdb.core.user.repository.UserQueryRepository
import com.thanksletter.storage.rdb.core.user.repository.UserSocialAccountQueryRepository
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 회원 탈퇴 통합 테스트")
internal class UserWithdrawalFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val THIRD_USER_SEQ = 3L
        private const val MEMO = "대학 동기"
        private const val NICKNAME = "지민"
        private const val STATUS_MESSAGE = "요즘 감사한 일이 많아요"
        private val SENT_AT: Instant = Instant.parse("2026-01-01T09:00:00Z")
    }

    @Autowired
    private lateinit var userWithdrawalFacade: UserWithdrawalFacade

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @Autowired
    private lateinit var noteQueryService: NoteQueryUseCase

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var userQueryService: UserQueryUseCase

    @Autowired
    private lateinit var notificationCommandService: NotificationCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @Autowired
    private lateinit var userQueryRepository: UserQueryRepository

    @Autowired
    private lateinit var userSocialAccountQueryRepository: UserSocialAccountQueryRepository

    @Autowired
    private lateinit var noteCommandService: NoteCommandUseCase

    @Autowired
    private lateinit var notificationQueryService: NotificationQueryUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = NICKNAME
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "윤기"
        )
    }

    @Test
    @DisplayName(value = "탈퇴하면 사용자에 탈퇴 표시만 남기고 닉네임은 유지한다.")
    fun userWithdrawalTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val user = findUserRow(userSeq = USER_SEQ)
        assertAll(
            { assertEquals(true, user["deleted"]) },
            { assertEquals(NICKNAME, user["nickname"]) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴하면 카카오 계정 연결을 지우지 않고 삭제 표시를 남긴다.")
    fun socialAccountDeletionTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val withdrawn = userQueryRepository.existsDeletedByProviderAndProviderSubject(
            provider = KAKAO.code,
            providerSubject = "subject-$USER_SEQ"
        )
        assertAll(
            { assertTrue(withdrawn) },
            { assertNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = USER_SEQ)) },
            { assertNotNull(userSocialAccountQueryRepository.findActiveByUserSeq(userSeq = OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 보낸 쪽지는 받은 사람에게 보낸 사람 이름 없이 보인다.")
    fun withdrawnSenderNicknameHiddenTest() {
        val command = NoteGuestNoteCreateCommand(
            senderUserSeq = USER_SEQ,
            recipientUserSeq = OTHER_USER_SEQ,
            content = "고마워",
            signature = NICKNAME,
            sentAt = SENT_AT
        )
        noteCommandService.createNoteByGuestNote(command = command)

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = cursor
        )
        assertAll(
            { assertEquals(1, notes.size) },
            { assertNull(notes[0].senderNickname) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자는 친구 목록에 보이지 않는다.")
    fun withdrawnFriendHiddenTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        val command = UserStatusMessageUpdateCommand(statusMessage = STATUS_MESSAGE)
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val friends = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = cursor
        )
        assertTrue(friends.none { it.userSeq == USER_SEQ })
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 닉네임과 프로필 사진은 미리보기에 보이지 않는다.")
    fun withdrawnUserPreviewHiddenTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val preview = userQueryService.findUserPreviewByUserSeq(userSeq = USER_SEQ)
        assertAll(
            { assertNull(preview.nickname) },
            { assertNull(preview.profileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자를 보낸 사람으로 하는 알림에는 탈퇴한 사용자의 닉네임을 넣지 않는다.")
    fun withdrawnActorNotificationNicknameHiddenTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val command = NotificationCreateCommand(
            userSeq = OTHER_USER_SEQ,
            type = FRIEND_ADDED,
            actorUserSeq = USER_SEQ
        )
        notificationCommandService.createNotification(command = command)

        val cursor = Cursor(
            index = null,
            limit = 20
        )
        val notifications = notificationQueryService.findNotificationsByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = cursor
        )
        assertAll(
            { assertEquals(1, notifications.size) },
            { assertFalse(notifications[0].message.contains(NICKNAME)) }
        )
    }

    @Test
    @DisplayName(value = "여러 기기에서 로그인한 사용자가 탈퇴하면 모든 로그인 세션이 삭제된다.")
    fun allLoginSessionDeletionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val firstToken = tokenCommandService.issueToken(command = command)
        val secondToken = tokenCommandService.issueToken(command = command)

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val firstException = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = firstToken.accessToken)
        }
        val secondException = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = secondToken.accessToken)
        }
        assertAll(
            { assertEquals(LOGIN_REQUIRED, firstException.codeAndMessage) },
            { assertEquals(LOGIN_REQUIRED, secondException.codeAndMessage) },
            { assertTrue(findUserLoginSessionIds(userSeq = USER_SEQ).isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "토큰을 재발급한 로그인 세션도 탈퇴하면 삭제된다.")
    fun reissuedLoginSessionDeletionTest() {
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)
        val reissuedToken = tokenCommandService.reissueToken(refreshToken = token.refreshToken)

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = reissuedToken.accessToken)
        }
        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "탈퇴해도 다른 사용자의 로그인 세션은 유지된다.")
    fun otherUserLoginSessionKeepTest() {
        val command = TokenIssueCommand(userSeq = OTHER_USER_SEQ)
        val otherToken = tokenCommandService.issueToken(command = command)

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val otherUser = tokenQueryService.findLoginUserByAccessToken(accessToken = otherToken.accessToken)
        assertEquals(OTHER_USER_SEQ, otherUser.userSeq)
    }

    @Test
    @DisplayName(value = "이미 탈퇴한 사용자가 다시 탈퇴를 요청하면 남아 있는 로그인 세션을 삭제한다.")
    fun repeatedWithdrawalLoginSessionDeletionTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        val command = TokenIssueCommand(userSeq = USER_SEQ)
        val token = tokenCommandService.issueToken(command = command)

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }
        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "탈퇴해도 상태 메시지는 삭제하지 않는다.")
    fun statusMessageKeepTest() {
        val command = UserStatusMessageUpdateCommand(statusMessage = STATUS_MESSAGE)
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertEquals(STATUS_MESSAGE, findUserRow(userSeq = USER_SEQ)["status_message"])
    }

    @Test
    @DisplayName(value = "탈퇴해도 내가 작성한 메모와 나에 대한 메모는 삭제하지 않는다.")
    fun friendMemoKeepTest() {
        insertUserSocialAccount(
            userSeq = THIRD_USER_SEQ,
            nickname = "민서"
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = OTHER_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            targetUserSeq = THIRD_USER_SEQ
        )
        val firstFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = OTHER_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = firstFriendMemoUpdateCommand
        )
        val secondFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = secondFriendMemoUpdateCommand
        )
        val thirdFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = THIRD_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            command = thirdFriendMemoUpdateCommand
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(MEMO, friendQueryService.findFriendBySourceAndTarget(source = USER_SEQ, target = OTHER_USER_SEQ)!!.memo) },
            { assertEquals(MEMO, friendQueryService.findFriendBySourceAndTarget(source = OTHER_USER_SEQ, target = USER_SEQ)!!.memo) },
            { assertEquals(MEMO, friendQueryService.findFriendBySourceAndTarget(source = OTHER_USER_SEQ, target = THIRD_USER_SEQ)!!.memo) }
        )
    }
}
