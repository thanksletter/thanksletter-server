package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.app.core.user.application.command.UserNicknameUpdateCommand
import com.thanksletter.app.core.user.application.command.UserPaperGuideUpdateCommand
import com.thanksletter.app.core.user.application.command.UserStatusMessageUpdateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.user.PaperGuide.COACH
import com.thanksletter.domain.user.PaperGuide.SHARE
import com.thanksletter.domain.user.PaperGuide.WELCOME
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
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

@DisplayName(value = "[IntegrationTest] 사용자 설정 통합 테스트")
internal class UserCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
    }

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
    }

    @Test
    @DisplayName(value = "가입한 사용자의 친구 목록은 공개 상태다.")
    fun defaultFriendListVisibilityTest() {
        assertTrue(findUserFriendListPublic(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "비공개한 친구 목록을 공개로 설정하면 공개 상태로 저장된다.")
    fun friendListPublicUpdateTest() {
        updateUserFriendListPrivate(userSeq = USER_SEQ)

        userCommandService.updateFriendListVisibility(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserFriendListVisibilityUpdateCommand(friendListPublic = true)
        )

        assertTrue(findUserFriendListPublic(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "공개한 친구 목록을 비공개로 설정하면 비공개 상태로 저장된다.")
    fun friendListPrivateUpdateTest() {
        userCommandService.updateFriendListVisibility(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserFriendListVisibilityUpdateCommand(friendListPublic = false)
        )

        assertFalse(findUserFriendListPublic(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 친구 목록 공개를 설정하면 UserTypeException이 발생한다.")
    fun withdrawnUserFriendListVisibilityUpdateTest() {
        updateUserDeleted(userSeq = USER_SEQ)

        val exception = assertThrows<UserTypeException> {
            userCommandService.updateFriendListVisibility(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = UserFriendListVisibilityUpdateCommand(friendListPublic = true)
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "가입한 사용자의 초대 링크 자동 친구 설정은 켜져 있다.")
    fun defaultInvitationAutoFriendTest() {
        assertTrue(findUserInvitationAutoFriend(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "초대 링크 자동 친구를 끄면 꺼진 상태로 저장된다.")
    fun invitationAutoFriendOffTest() {
        userCommandService.updateInvitationAutoFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = false)
        )

        assertFalse(findUserInvitationAutoFriend(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "끈 초대 링크 자동 친구를 켜면 켜진 상태로 저장된다.")
    fun invitationAutoFriendOnTest() {
        updateUserInvitationAutoFriendOff(userSeq = USER_SEQ)

        userCommandService.updateInvitationAutoFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = true)
        )

        assertTrue(findUserInvitationAutoFriend(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "닉네임을 변경하면 변경한 닉네임이 저장된다.")
    fun nicknameUpdateTest() {
        userCommandService.updateNickname(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserNicknameUpdateCommand(nickname = "새 닉네임")
        )

        assertEquals("새 닉네임", findNicknameByProviderSubject(providerSubject = "subject-$USER_SEQ"))
    }

    @Test
    @DisplayName(value = "자동 생성 닉네임 형식으로 닉네임을 변경하면 CommonException이 발생한다.")
    fun randomFormatNicknameUpdateTest() {
        val exception = assertThrows<CommonException> {
            userCommandService.updateNickname(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = UserNicknameUpdateCommand(nickname = "행복한토끼_1234")
            )
        }

        assertAll(
            { assertEquals(BAD_REQUEST, exception.codeAndMessage) },
            { assertEquals("지민", findNicknameByProviderSubject(providerSubject = "subject-$USER_SEQ")) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 닉네임을 변경하면 UserTypeException이 발생한다.")
    fun withdrawnUserNicknameUpdateTest() {
        updateUserDeleted(userSeq = USER_SEQ)

        val exception = assertThrows<UserTypeException> {
            userCommandService.updateNickname(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = UserNicknameUpdateCommand(nickname = "새 닉네임")
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "상태 메시지를 변경하면 변경한 상태 메시지가 저장된다.")
    fun statusMessageUpdateTest() {
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserStatusMessageUpdateCommand(statusMessage = "요즘 감사한 일이 많아요")
        )

        assertEquals("요즘 감사한 일이 많아요", findUserRow(userSeq = USER_SEQ)["status_message"])
    }

    @Test
    @DisplayName(value = "상태 메시지를 비우면 저장된 상태 메시지가 삭제된다.")
    fun statusMessageDeleteTest() {
        updateUserStatusMessage(
            userSeq = USER_SEQ,
            statusMessage = "요즘 감사한 일이 많아요"
        )

        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserStatusMessageUpdateCommand(statusMessage = null)
        )

        assertNull(findUserRow(userSeq = USER_SEQ)["status_message"])
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 상태 메시지를 변경하면 UserTypeException이 발생한다.")
    fun withdrawnUserStatusMessageUpdateTest() {
        updateUserDeleted(userSeq = USER_SEQ)

        val exception = assertThrows<UserTypeException> {
            userCommandService.updateStatusMessage(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = UserStatusMessageUpdateCommand(statusMessage = "요즘 감사한 일이 많아요")
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "가입한 사용자는 롤링 페이퍼 안내를 확인하지 않은 상태다.")
    fun defaultPaperGuideSeenTest() {
        assertAll(
            { assertFalse(findUserPaperWelcomeSeen(userSeq = USER_SEQ)) },
            { assertFalse(findUserPaperCoachSeen(userSeq = USER_SEQ)) },
            { assertFalse(findUserPaperShareSeen(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "환영 안내를 확인하면 환영 안내만 확인한 상태로 저장된다.")
    fun paperWelcomeGuideSeenTest() {
        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserPaperGuideUpdateCommand(guide = WELCOME)
        )

        assertAll(
            { assertTrue(findUserPaperWelcomeSeen(userSeq = USER_SEQ)) },
            { assertFalse(findUserPaperCoachSeen(userSeq = USER_SEQ)) },
            { assertFalse(findUserPaperShareSeen(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇 붙이기 안내를 확인하면 포스트잇 붙이기 안내만 확인한 상태로 저장된다.")
    fun paperCoachGuideSeenTest() {
        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserPaperGuideUpdateCommand(guide = COACH)
        )

        assertAll(
            { assertFalse(findUserPaperWelcomeSeen(userSeq = USER_SEQ)) },
            { assertTrue(findUserPaperCoachSeen(userSeq = USER_SEQ)) },
            { assertFalse(findUserPaperShareSeen(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "공유 권유 안내를 확인하면 공유 권유 안내만 확인한 상태로 저장된다.")
    fun paperShareGuideSeenTest() {
        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserPaperGuideUpdateCommand(guide = SHARE)
        )

        assertAll(
            { assertFalse(findUserPaperWelcomeSeen(userSeq = USER_SEQ)) },
            { assertFalse(findUserPaperCoachSeen(userSeq = USER_SEQ)) },
            { assertTrue(findUserPaperShareSeen(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "이미 확인한 안내를 다시 확인해도 확인한 상태가 유지된다.")
    fun paperGuideSeenAgainTest() {
        updateUserPaperGuideSeen(userSeq = USER_SEQ)

        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = UserPaperGuideUpdateCommand(guide = WELCOME)
        )

        assertAll(
            { assertTrue(findUserPaperWelcomeSeen(userSeq = USER_SEQ)) },
            { assertTrue(findUserPaperCoachSeen(userSeq = USER_SEQ)) },
            { assertTrue(findUserPaperShareSeen(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 안내를 확인하면 UserTypeException이 발생한다.")
    fun withdrawnUserPaperGuideUpdateTest() {
        updateUserDeleted(userSeq = USER_SEQ)

        val exception = assertThrows<UserTypeException> {
            userCommandService.updatePaperGuide(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = UserPaperGuideUpdateCommand(guide = COACH)
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }
}
