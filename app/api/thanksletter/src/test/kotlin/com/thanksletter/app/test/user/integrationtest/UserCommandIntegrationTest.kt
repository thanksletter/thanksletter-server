package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.dto.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserNicknameUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserPaperGuideUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserStatusMessageUpdateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.user.PaperGuide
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

    @Autowired
    private lateinit var userQueryService: UserQueryUseCase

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
        assertEquals(true, userQueryService.findFriendListPublicByUserSeq(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "비공개한 친구 목록을 공개로 설정하면 공개 상태로 저장된다.")
    fun friendListPublicUpdateTest() {
        val userFriendListVisibilityUpdateCommand = UserFriendListVisibilityUpdateCommand(friendListPublic = false)
        userCommandService.updateFriendListVisibility(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = userFriendListVisibilityUpdateCommand
        )
        val previousFriendListPublic = userQueryService.findFriendListPublicByUserSeq(userSeq = USER_SEQ)

        val command = UserFriendListVisibilityUpdateCommand(friendListPublic = true)
        userCommandService.updateFriendListVisibility(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(false, previousFriendListPublic) },
            { assertEquals(true, userQueryService.findFriendListPublicByUserSeq(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "공개한 친구 목록을 비공개로 설정하면 비공개 상태로 저장된다.")
    fun friendListPrivateUpdateTest() {
        val command = UserFriendListVisibilityUpdateCommand(friendListPublic = false)
        userCommandService.updateFriendListVisibility(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        assertEquals(false, userQueryService.findFriendListPublicByUserSeq(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 친구 목록 공개를 설정하면 UserTypeException이 발생한다.")
    fun withdrawnUserFriendListVisibilityUpdateTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val command = UserFriendListVisibilityUpdateCommand(friendListPublic = true)
        val exception = assertThrows<UserTypeException> {
            userCommandService.updateFriendListVisibility(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "가입한 사용자의 초대 링크 자동 친구 설정은 켜져 있다.")
    fun defaultInvitationAutoFriendTest() {
        assertEquals(true, userQueryService.findInvitationAutoFriendByUserSeq(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "초대 링크 자동 친구를 끄면 꺼진 상태로 저장된다.")
    fun invitationAutoFriendOffTest() {
        val command = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = false)
        userCommandService.updateInvitationAutoFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        assertEquals(false, userQueryService.findInvitationAutoFriendByUserSeq(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "끈 초대 링크 자동 친구를 켜면 켜진 상태로 저장된다.")
    fun invitationAutoFriendOnTest() {
        val userInvitationAutoFriendUpdateCommand = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = false)
        userCommandService.updateInvitationAutoFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = userInvitationAutoFriendUpdateCommand
        )
        val previousInvitationAutoFriend = userQueryService.findInvitationAutoFriendByUserSeq(userSeq = USER_SEQ)

        val command = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = true)
        userCommandService.updateInvitationAutoFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(false, previousInvitationAutoFriend) },
            { assertEquals(true, userQueryService.findInvitationAutoFriendByUserSeq(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "닉네임을 변경하면 변경한 닉네임이 저장된다.")
    fun nicknameUpdateTest() {
        val command = UserNicknameUpdateCommand(nickname = "새 닉네임")
        userCommandService.updateNickname(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        assertEquals("새 닉네임", userQueryService.findNicknameByUserSeq(userSeq = USER_SEQ))
    }

    @Test
    @DisplayName(value = "자동 생성 닉네임 형식으로 닉네임을 변경하면 CommonException이 발생한다.")
    fun randomFormatNicknameUpdateTest() {
        val command = UserNicknameUpdateCommand(nickname = "행복한토끼_1234")
        val exception = assertThrows<CommonException> {
            userCommandService.updateNickname(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(BAD_REQUEST, exception.codeAndMessage) },
            { assertEquals("지민", userQueryService.findNicknameByUserSeq(userSeq = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 닉네임을 변경하면 UserTypeException이 발생한다.")
    fun withdrawnUserNicknameUpdateTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val command = UserNicknameUpdateCommand(nickname = "새 닉네임")
        val exception = assertThrows<UserTypeException> {
            userCommandService.updateNickname(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "상태 메시지를 변경하면 변경한 상태 메시지가 저장된다.")
    fun statusMessageUpdateTest() {
        val command = UserStatusMessageUpdateCommand(statusMessage = "요즘 감사한 일이 많아요")
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertEquals("요즘 감사한 일이 많아요", userProfile.statusMessage)
    }

    @Test
    @DisplayName(value = "상태 메시지를 비우면 저장된 상태 메시지가 삭제된다.")
    fun statusMessageDeleteTest() {
        val userStatusMessageUpdateCommand = UserStatusMessageUpdateCommand(statusMessage = "요즘 감사한 일이 많아요")
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = userStatusMessageUpdateCommand
        )
        val previousUserProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val command = UserStatusMessageUpdateCommand(statusMessage = null)
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertEquals("요즘 감사한 일이 많아요", previousUserProfile.statusMessage) },
            { assertNull(userProfile.statusMessage) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 상태 메시지를 변경하면 UserTypeException이 발생한다.")
    fun withdrawnUserStatusMessageUpdateTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val command = UserStatusMessageUpdateCommand(statusMessage = "요즘 감사한 일이 많아요")
        val exception = assertThrows<UserTypeException> {
            userCommandService.updateStatusMessage(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "가입한 사용자는 롤링 페이퍼 안내를 확인하지 않은 상태다.")
    fun defaultPaperGuideSeenTest() {
        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertFalse(userProfile.paperWelcomeSeen) },
            { assertFalse(userProfile.paperCoachSeen) },
            { assertFalse(userProfile.paperShareSeen) }
        )
    }

    @Test
    @DisplayName(value = "환영 안내를 확인하면 환영 안내만 확인한 상태로 저장된다.")
    fun paperWelcomeGuideSeenTest() {
        val command = UserPaperGuideUpdateCommand(guide = WELCOME)
        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertTrue(userProfile.paperWelcomeSeen) },
            { assertFalse(userProfile.paperCoachSeen) },
            { assertFalse(userProfile.paperShareSeen) }
        )
    }

    @Test
    @DisplayName(value = "포스트잇 붙이기 안내를 확인하면 포스트잇 붙이기 안내만 확인한 상태로 저장된다.")
    fun paperCoachGuideSeenTest() {
        val command = UserPaperGuideUpdateCommand(guide = COACH)
        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertFalse(userProfile.paperWelcomeSeen) },
            { assertTrue(userProfile.paperCoachSeen) },
            { assertFalse(userProfile.paperShareSeen) }
        )
    }

    @Test
    @DisplayName(value = "공유 권유 안내를 확인하면 공유 권유 안내만 확인한 상태로 저장된다.")
    fun paperShareGuideSeenTest() {
        val command = UserPaperGuideUpdateCommand(guide = SHARE)
        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertFalse(userProfile.paperWelcomeSeen) },
            { assertFalse(userProfile.paperCoachSeen) },
            { assertTrue(userProfile.paperShareSeen) }
        )
    }

    @Test
    @DisplayName(value = "이미 확인한 안내를 다시 확인해도 확인한 상태가 유지된다.")
    fun paperGuideSeenAgainTest() {
        PaperGuide.entries.forEach {
            val userPaperGuideUpdateCommand = UserPaperGuideUpdateCommand(guide = it)
            userCommandService.updatePaperGuide(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = userPaperGuideUpdateCommand
            )
        }

        val command = UserPaperGuideUpdateCommand(guide = WELCOME)
        userCommandService.updatePaperGuide(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val userProfile = userQueryService.findUserProfile(tlUser = createThanksLetterUser(userSeq = USER_SEQ))
        assertAll(
            { assertTrue(userProfile.paperWelcomeSeen) },
            { assertTrue(userProfile.paperCoachSeen) },
            { assertTrue(userProfile.paperShareSeen) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자가 안내를 확인하면 UserTypeException이 발생한다.")
    fun withdrawnUserPaperGuideUpdateTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = USER_SEQ))

        val command = UserPaperGuideUpdateCommand(guide = COACH)
        val exception = assertThrows<UserTypeException> {
            userCommandService.updatePaperGuide(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }
}
