package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.TokenCommandUseCase
import com.thanksletter.app.core.user.application.TokenQueryUseCase
import com.thanksletter.app.core.user.application.command.TokenIssueCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.LOGIN_REQUIRED
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.app.core.user.facade.UserWithdrawalFacade
import com.thanksletter.storage.rdb.core.user.entity.UserJpaEntity.Companion.WITHDRAWN_USER_NICKNAME
import org.junit.jupiter.api.Assertions.assertEquals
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
        private const val PHONE_NUMBER = "encrypted-phone-number"
    }

    @Autowired
    private lateinit var userWithdrawalFacade: UserWithdrawalFacade

    @Autowired
    private lateinit var tokenCommandService: TokenCommandUseCase

    @Autowired
    private lateinit var tokenQueryService: TokenQueryUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = OTHER_USER_SEQ,
            nickname = "윤기"
        )
    }

    @Test
    @DisplayName(value = "탈퇴하면 사용자를 삭제하고 닉네임을 탈퇴한 사용자로 변경하고 휴대폰 번호를 비운다.")
    fun userWithdrawalTest() {
        updateUserPhoneNumber(
            userSeq = USER_SEQ,
            phoneNumber = PHONE_NUMBER
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val user = findUserRow(userSeq = USER_SEQ)
        assertAll(
            { assertEquals(true, user["deleted"]) },
            { assertEquals(WITHDRAWN_USER_NICKNAME, user["nickname"]) },
            { assertNull(user["phone_number"]) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴하면 카카오 계정 연결을 삭제한다.")
    fun socialAccountDeletionTest() {
        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertEquals(0L, countUserSocialAccountsByUserSeq(userSeq = USER_SEQ))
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
    @DisplayName(value = "탈퇴하면 상태 메시지를 삭제한다.")
    fun statusMessageDeletionTest() {
        updateUserStatusMessage(
            userSeq = USER_SEQ,
            statusMessage = "요즘 감사한 일이 많아요"
        )

        userWithdrawalFacade.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        assertNull(findUserRow(userSeq = USER_SEQ)["status_message"])
    }

    @Test
    @DisplayName(value = "탈퇴하면 내가 작성한 메모와 나에 대한 메모를 삭제하고 다른 사용자 사이의 메모는 유지한다.")
    fun friendMemoDeletionTest() {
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
            { assertNull(findFriendMemo(source = USER_SEQ, target = OTHER_USER_SEQ)) },
            { assertNull(findFriendMemo(source = OTHER_USER_SEQ, target = USER_SEQ)) },
            { assertEquals(MEMO, findFriendMemo(source = OTHER_USER_SEQ, target = THIRD_USER_SEQ)) }
        )
    }
}
