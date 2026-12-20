package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendInvitationCommandUseCase
import com.thanksletter.app.core.friend.application.FriendInvitationQueryUseCase
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 친구 초대 링크 조회 통합 테스트")
internal class FriendInvitationQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val INVITER_USER_SEQ = 1L
        private const val INVITEE_USER_SEQ = 2L
        private const val INVITER_NICKNAME = "지민"
        private const val UNKNOWN_TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
        private const val INVITER_PROFILE_IMAGE_URL = "https://image.example.com/inviter.jpg"
    }

    @Autowired
    private lateinit var friendInvitationQueryService: FriendInvitationQueryUseCase

    @Autowired
    private lateinit var friendInvitationCommandService: FriendInvitationCommandUseCase

    private lateinit var token: String

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = INVITER_USER_SEQ,
            nickname = INVITER_NICKNAME
        )
        insertUserSocialAccount(
            userSeq = INVITEE_USER_SEQ,
            nickname = "민준"
        )
        token = friendInvitationCommandService.issueFriendInvitation(tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ))
    }

    @Test
    @DisplayName(value = "초대 링크를 조회하면 초대한 사람의 식별자와 닉네임을 응답한다.")
    fun friendInvitationInviterFindTest() {
        val inviter = friendInvitationQueryService.findFriendInvitationInviter(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            token = token
        )

        assertAll(
            { assertEquals(INVITER_USER_SEQ, inviter.inviterUserSeq) },
            { assertEquals(INVITER_NICKNAME, inviter.nickname) },
            { assertFalse(inviter.own) },
            { assertFalse(inviter.friend) }
        )
    }

    @Test
    @DisplayName(value = "내 초대 링크를 조회하면 내 링크 여부가 참이다.")
    fun ownFriendInvitationFindTest() {
        val inviter = friendInvitationQueryService.findFriendInvitationInviter(
            tlUser = createThanksLetterUser(userSeq = INVITER_USER_SEQ),
            token = token
        )

        assertTrue(inviter.own)
    }

    @Test
    @DisplayName(value = "이미 친구인 사람의 초대 링크를 조회하면 친구 여부가 참이다.")
    fun friendInviterFindTest() {
        insertFriends(
            source = INVITER_USER_SEQ,
            target = INVITEE_USER_SEQ,
            deleted = false
        )

        val inviter = friendInvitationQueryService.findFriendInvitationInviter(
            tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
            token = token
        )

        assertTrue(inviter.friend)
    }

    @Test
    @DisplayName(value = "없는 초대 링크를 조회하면 FriendTypeException이 발생한다.")
    fun unknownFriendInvitationFindRejectionTest() {
        val exception = assertThrows<FriendTypeException> {
            friendInvitationQueryService.findFriendInvitationInviter(
                tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
                token = UNKNOWN_TOKEN
            )
        }

        assertEquals(FRIEND_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "초대한 사람이 나를 차단했으면 FriendTypeException이 발생한다.")
    fun blockedFriendInvitationFindRejectionTest() {
        insertUserBlock(
            blockerUserSeq = INVITER_USER_SEQ,
            blockedUserSeq = INVITEE_USER_SEQ
        )

        val exception = assertThrows<FriendTypeException> {
            friendInvitationQueryService.findFriendInvitationInviter(
                tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
                token = token
            )
        }

        assertEquals(FRIEND_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "초대한 사람이 탈퇴했으면 FriendTypeException이 발생한다.")
    fun withdrawnInviterFriendInvitationFindRejectionTest() {
        jdbcTemplate.update(
            "UPDATE user SET deleted = TRUE WHERE seq = ?",
            INVITER_USER_SEQ
        )

        val exception = assertThrows<FriendTypeException> {
            friendInvitationQueryService.findFriendInvitationInviter(
                tlUser = createThanksLetterUser(userSeq = INVITEE_USER_SEQ),
                token = token
            )
        }

        assertEquals(FRIEND_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "초대 링크 미리보기를 조회하면 초대한 사람의 닉네임과 프로필 사진 주소만 응답한다.")
    fun friendInvitationPreviewFindTest() {
        jdbcTemplate.update(
            "UPDATE user_social_account SET profile_image_url = ? WHERE user_seq = ?",
            INVITER_PROFILE_IMAGE_URL,
            INVITER_USER_SEQ
        )

        val preview = friendInvitationQueryService.findFriendInvitationPreview(token = token)

        assertAll(
            { assertEquals(INVITER_NICKNAME, preview.inviterNickname) },
            { assertEquals(INVITER_PROFILE_IMAGE_URL, preview.inviterProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "초대한 사람이 탈퇴한 초대 링크 미리보기를 조회하면 닉네임과 프로필 사진 주소는 null이다.")
    fun withdrawnInviterFriendInvitationPreviewFindTest() {
        updateUserDeleted(userSeq = INVITER_USER_SEQ)

        val preview = friendInvitationQueryService.findFriendInvitationPreview(token = token)

        assertAll(
            { assertNull(preview.inviterNickname) },
            { assertNull(preview.inviterProfileImageUrl) }
        )
    }

    @Test
    @DisplayName(value = "없는 초대 링크 미리보기를 조회하면 FriendTypeException이 발생한다.")
    fun unknownFriendInvitationPreviewFindRejectionTest() {
        val exception = assertThrows<FriendTypeException> {
            friendInvitationQueryService.findFriendInvitationPreview(token = UNKNOWN_TOKEN)
        }

        assertEquals(FRIEND_INVITATION_NOT_FOUND, exception.codeAndMessage)
    }
}
