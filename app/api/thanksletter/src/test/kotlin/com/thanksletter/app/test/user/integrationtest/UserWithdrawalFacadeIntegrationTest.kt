package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.notification.application.NotificationCommandUseCase
import com.thanksletter.app.core.notification.application.command.NotificationCreateCommand
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.modules.api.paging.Cursor
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertAll
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DuplicateKeyException

@DisplayName(value = "[IntegrationTest] 회원 탈퇴 통합 테스트")
internal class UserWithdrawalFacadeIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val OTHER_USER_SEQ = 2L
        private const val THIRD_USER_SEQ = 3L
        private const val MEMO = "대학 동기"
        private const val PHONE_NUMBER = "encrypted-phone-number"
        private const val NICKNAME = "지민"
        private const val STATUS_MESSAGE = "요즘 감사한 일이 많아요"
        private val SENT_AT: LocalDateTime = LocalDateTime.of(2026, 1, 1, 9, 0)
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
    @DisplayName(value = "탈퇴하면 사용자에 탈퇴 표시만 남기고 닉네임과 휴대폰 번호는 유지한다.")
    fun userWithdrawalTest() {
        updateUserPhoneNumber(
            userSeq = USER_SEQ,
            phoneNumber = PHONE_NUMBER
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val user = findUserRow(userSeq = USER_SEQ)
        assertAll(
            { assertEquals(true, user["deleted"]) },
            { assertEquals(NICKNAME, user["nickname"]) },
            { assertEquals(PHONE_NUMBER, user["phone_number"]) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴하면 카카오 계정 연결을 지우지 않고 삭제 표시를 남긴다.")
    fun socialAccountDeletionTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(1L, countUserSocialAccountsByUserSeq(userSeq = USER_SEQ)) },
            { assertEquals(listOf(true), findUserSocialAccountDeletedByUserSeq(userSeq = USER_SEQ)) },
            { assertEquals(listOf(false), findUserSocialAccountDeletedByUserSeq(userSeq = OTHER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 휴대폰 번호로 다른 사용자가 인증할 수 있다.")
    fun withdrawnUserPhoneNumberReuseTest() {
        updateUserPhoneNumber(
            userSeq = USER_SEQ,
            phoneNumber = PHONE_NUMBER
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        updateUserPhoneNumber(
            userSeq = OTHER_USER_SEQ,
            phoneNumber = PHONE_NUMBER
        )

        assertAll(
            { assertEquals(PHONE_NUMBER, findUserRow(userSeq = USER_SEQ)["phone_number"]) },
            { assertEquals(PHONE_NUMBER, findUserRow(userSeq = OTHER_USER_SEQ)["phone_number"]) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴하지 않은 사용자끼리는 같은 휴대폰 번호로 인증할 수 없다.")
    fun activeUserPhoneNumberDuplicateRejectionTest() {
        updateUserPhoneNumber(
            userSeq = USER_SEQ,
            phoneNumber = PHONE_NUMBER
        )

        assertThrows<DuplicateKeyException> {
            updateUserPhoneNumber(
                userSeq = OTHER_USER_SEQ,
                phoneNumber = PHONE_NUMBER
            )
        }
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 보낸 쪽지는 받은 사람에게 보낸 사람 이름 없이 보인다.")
    fun withdrawnSenderNicknameHiddenTest() {
        insertNote(
            senderUserSeq = USER_SEQ,
            recipientUserSeq = OTHER_USER_SEQ,
            content = "고마워",
            createdAt = SENT_AT,
            readAt = null
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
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
    @DisplayName(value = "탈퇴한 사용자는 친구 목록에 보이지 않는다.")
    fun withdrawnFriendHiddenTest() {
        insertFriends(
            source = USER_SEQ,
            target = OTHER_USER_SEQ,
            deleted = false
        )
        updateUserStatusMessage(
            userSeq = USER_SEQ,
            statusMessage = STATUS_MESSAGE
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val friends = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = 20
            )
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

        notificationCommandService.createNotification(
            command = NotificationCreateCommand(
                userSeq = OTHER_USER_SEQ,
                type = FRIEND_ADDED,
                actorUserSeq = USER_SEQ
            )
        )

        val messages = findNotificationMessages(userSeq = OTHER_USER_SEQ)
        assertAll(
            { assertEquals(1, messages.size) },
            { assertFalse(messages[0].contains(NICKNAME)) }
        )
    }

    @Test
    @DisplayName(value = "여러 기기에서 로그인한 사용자가 탈퇴하면 모든 로그인 세션이 삭제된다.")
    fun allLoginSessionDeletionTest() {
        val firstToken = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))
        val secondToken = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))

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
        val token = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))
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
        val otherToken = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = OTHER_USER_SEQ))

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val otherUser = tokenQueryService.findLoginUserByAccessToken(accessToken = otherToken.accessToken)
        assertEquals(OTHER_USER_SEQ, otherUser.userSeq)
    }

    @Test
    @DisplayName(value = "이미 탈퇴한 사용자가 다시 탈퇴를 요청하면 남아 있는 로그인 세션을 삭제한다.")
    fun repeatedWithdrawalLoginSessionDeletionTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        val token = tokenCommandService.issueToken(command = TokenIssueCommand(userSeq = USER_SEQ))

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val exception = assertThrows<UserTypeException> {
            tokenQueryService.findLoginUserByAccessToken(accessToken = token.accessToken)
        }
        assertEquals(LOGIN_REQUIRED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "탈퇴해도 상태 메시지는 삭제하지 않는다.")
    fun statusMessageKeepTest() {
        updateUserStatusMessage(
            userSeq = USER_SEQ,
            statusMessage = STATUS_MESSAGE
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertEquals(STATUS_MESSAGE, findUserRow(userSeq = USER_SEQ)["status_message"])
    }

    @Test
    @DisplayName(value = "탈퇴해도 내가 작성한 메모와 나에 대한 메모는 삭제하지 않는다.")
    fun friendMemoKeepTest() {
        insertFriends(
            source = USER_SEQ,
            target = OTHER_USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = OTHER_USER_SEQ,
            target = THIRD_USER_SEQ,
            deleted = false
        )
        updateFriendMemo(
            source = USER_SEQ,
            target = OTHER_USER_SEQ,
            memo = MEMO
        )
        updateFriendMemo(
            source = OTHER_USER_SEQ,
            target = USER_SEQ,
            memo = MEMO
        )
        updateFriendMemo(
            source = OTHER_USER_SEQ,
            target = THIRD_USER_SEQ,
            memo = MEMO
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertAll(
            { assertEquals(MEMO, findFriendMemo(source = USER_SEQ, target = OTHER_USER_SEQ)) },
            { assertEquals(MEMO, findFriendMemo(source = OTHER_USER_SEQ, target = USER_SEQ)) },
            { assertEquals(MEMO, findFriendMemo(source = OTHER_USER_SEQ, target = THIRD_USER_SEQ)) }
        )
    }
}
