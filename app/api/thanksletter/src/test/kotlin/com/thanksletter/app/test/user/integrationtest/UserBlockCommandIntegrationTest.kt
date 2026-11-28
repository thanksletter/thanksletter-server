package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_BLOCKED_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_BLOCK_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestStatus.ACCEPTED
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestStatus.DECLINED
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestStatus.PENDING
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 사용자 차단, 차단 해제 통합 테스트")
internal class UserBlockCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val BLOCKER_USER_SEQ = 1L
        private const val BLOCKED_USER_SEQ = 2L
        private const val MISSING_USER_SEQ = 99L
        private val BLOCKED_AT: Instant = Instant.parse("2026-11-28T12:00:00.123456Z")
    }

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = BLOCKER_USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = BLOCKED_USER_SEQ,
            nickname = "민서"
        )
    }

    @Test
    @DisplayName(value = "사용자를 차단하면 차단 정보가 저장된다.")
    fun userBlockTest() {
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = UserBlockCreateCommand(
                blockedUserSeq = BLOCKED_USER_SEQ,
                blockedAt = BLOCKED_AT
            )
        )

        val userBlocks = findUserBlockRows()
        assertAll(
            { assertEquals(1, userBlocks.size) },
            { assertEquals(BLOCKER_USER_SEQ, userBlocks.first()["blocker_user_seq"]) },
            { assertEquals(BLOCKED_USER_SEQ, userBlocks.first()["blocked_user_seq"]) },
            { assertFalse(userBlocks.first()["deleted"] as Boolean) }
        )
    }

    @Test
    @DisplayName(value = "친구인 사용자를 차단하면 양방향 친구 관계가 모두 삭제된다.")
    fun friendUserBlockTest() {
        insertFriends(
            source = BLOCKER_USER_SEQ,
            target = BLOCKED_USER_SEQ,
            deleted = false
        )

        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = UserBlockCreateCommand(
                blockedUserSeq = BLOCKED_USER_SEQ,
                blockedAt = BLOCKED_AT
            )
        )

        assertAll(
            { assertTrue(findFriendRows().all { it["deleted"] as Boolean }) },
            { assertEquals(LocalDateTime.ofInstant(BLOCKED_AT, UTC), findFriendDeletedAt()) }
        )
    }

    @Test
    @DisplayName(value = "차단하면 서로 대기 중인 친구 요청은 거절 상태가 되고 처리한 요청은 그대로 남는다.")
    fun pendingFriendRequestDeclineTest() {
        insertFriendRequest(
            requesterUserSeq = BLOCKED_USER_SEQ,
            receiverUserSeq = BLOCKER_USER_SEQ,
            status = PENDING.name
        )
        insertFriendRequest(
            requesterUserSeq = BLOCKER_USER_SEQ,
            receiverUserSeq = BLOCKED_USER_SEQ,
            status = ACCEPTED.name
        )

        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = UserBlockCreateCommand(
                blockedUserSeq = BLOCKED_USER_SEQ,
                blockedAt = BLOCKED_AT
            )
        )

        assertAll(
            { assertEquals(DECLINED.name, findFriendRequestStatus(requesterUserSeq = BLOCKED_USER_SEQ, receiverUserSeq = BLOCKER_USER_SEQ)) },
            { assertEquals(ACCEPTED.name, findFriendRequestStatus(requesterUserSeq = BLOCKER_USER_SEQ, receiverUserSeq = BLOCKED_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "차단을 해제했던 사용자를 다시 차단하면 기존 차단 정보가 복구된다.")
    fun unblockedUserBlockAgainTest() {
        insertUserBlock(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        updateUserBlockDeleted()

        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = UserBlockCreateCommand(
                blockedUserSeq = BLOCKED_USER_SEQ,
                blockedAt = BLOCKED_AT
            )
        )

        val userBlocks = findUserBlockRows()
        assertAll(
            { assertEquals(1, userBlocks.size) },
            { assertFalse(userBlocks.first()["deleted"] as Boolean) }
        )
    }

    @Test
    @DisplayName(value = "이미 차단한 사용자를 다시 차단하면 UserTypeException이 발생한다.")
    fun alreadyBlockedUserBlockTest() {
        insertUserBlock(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )

        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = UserBlockCreateCommand(
                    blockedUserSeq = BLOCKED_USER_SEQ,
                    blockedAt = BLOCKED_AT
                )
            )
        }

        assertEquals(ALREADY_BLOCKED_USER, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 사용자를 차단하면 UserTypeException이 발생한다.")
    fun missingUserBlockTest() {
        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = UserBlockCreateCommand(
                    blockedUserSeq = MISSING_USER_SEQ,
                    blockedAt = BLOCKED_AT
                )
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "자기 자신을 차단하면 CommonException이 발생한다.")
    fun selfUserBlockTest() {
        val exception = assertThrows<CommonException> {
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = UserBlockCreateCommand(
                    blockedUserSeq = BLOCKER_USER_SEQ,
                    blockedAt = BLOCKED_AT
                )
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "차단을 해제하면 차단 정보가 삭제 상태로 저장되고 친구 관계는 복구되지 않는다.")
    fun userUnblockTest() {
        insertUserBlock(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        insertFriends(
            userSeq = BLOCKER_USER_SEQ,
            otherUserSeq = BLOCKED_USER_SEQ,
            deleted = true
        )

        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            blockedUserSeq = BLOCKED_USER_SEQ
        )

        assertAll(
            { assertTrue(findUserBlockRows().first()["deleted"] as Boolean) },
            { assertTrue(findFriendRows().all { it["deleted"] as Boolean }) }
        )
    }

    @Test
    @DisplayName(value = "차단하지 않은 사용자의 차단을 해제하면 UserTypeException이 발생한다.")
    fun notBlockedUserUnblockTest() {
        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.unblockUserByBlockedUserSeq(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                blockedUserSeq = BLOCKED_USER_SEQ
            )
        }

        assertEquals(USER_BLOCK_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "상대가 나를 차단했어도 내가 차단을 해제하면 UserTypeException이 발생한다.")
    fun blockedByOtherUserUnblockTest() {
        insertUserBlock(
            blockerUserSeq = BLOCKED_USER_SEQ,
            blockedUserSeq = BLOCKER_USER_SEQ
        )

        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.unblockUserByBlockedUserSeq(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                blockedUserSeq = BLOCKED_USER_SEQ
            )
        }

        assertAll(
            { assertEquals(USER_BLOCK_NOT_FOUND, exception.codeAndMessage) },
            { assertFalse(findUserBlockRows().first()["deleted"] as Boolean) }
        )
    }

    @Test
    @DisplayName(value = "이미 해제한 차단을 다시 해제하면 UserTypeException이 발생한다.")
    fun unblockedUserUnblockAgainTest() {
        insertUserBlock(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        updateUserBlockDeleted()

        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.unblockUserByBlockedUserSeq(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                blockedUserSeq = BLOCKED_USER_SEQ
            )
        }

        assertEquals(USER_BLOCK_NOT_FOUND, exception.codeAndMessage)
    }
}
