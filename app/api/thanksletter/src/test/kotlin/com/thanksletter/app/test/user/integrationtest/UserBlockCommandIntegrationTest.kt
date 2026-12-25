package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.ALREADY_BLOCKED_USER
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_BLOCK_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserCodeAndMessage.USER_NOT_FOUND
import com.thanksletter.app.core.user.exception.UserTypeException
import com.thanksletter.domain.friend.FriendRequestStatus.PENDING
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestCommandRepository
import com.thanksletter.storage.rdb.core.user.repository.UserBlockQueryRepository
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 사용자 차단, 차단 해제 통합 테스트")
internal class UserBlockCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val BLOCKER_USER_SEQ = 1L
        private const val BLOCKED_USER_SEQ = 2L
        private const val MISSING_USER_SEQ = 99L
    }

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendRequestQueryService: FriendRequestQueryUseCase

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var friendRequestCommandRepository: FriendRequestCommandRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @Autowired
    private lateinit var userBlockQueryRepository: UserBlockQueryRepository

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
        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = command
        )

        val userBlock = userBlockQueryRepository.findByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        assertAll(
            { assertNotNull(userBlock) },
            { assertEquals(false, userBlock?.deleted) }
        )
    }

    @Test
    @DisplayName(value = "친구인 사용자를 차단해도 양방향 친구 관계는 그대로 유지된다.")
    fun friendUserBlockTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            targetUserSeq = BLOCKED_USER_SEQ
        )

        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = BLOCKER_USER_SEQ, target = BLOCKED_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = BLOCKED_USER_SEQ, target = BLOCKER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "차단해도 서로 대기 중인 친구 요청은 대기 상태로 남는다.")
    fun pendingFriendRequestKeepTest() {
        val firstFriendRequest = FriendRequestJpaEntity(
            requesterUserSeq = BLOCKED_USER_SEQ,
            receiverUserSeq = BLOCKER_USER_SEQ
        )
        val secondFriendRequest = FriendRequestJpaEntity(
            requesterUserSeq = BLOCKER_USER_SEQ,
            receiverUserSeq = BLOCKED_USER_SEQ
        )
        transactionTemplate.executeWithoutResult {
            friendRequestCommandRepository.save(friendRequest = firstFriendRequest)
            friendRequestCommandRepository.save(friendRequest = secondFriendRequest)
        }

        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(PENDING, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = BLOCKED_USER_SEQ, receiverUserSeq = BLOCKER_USER_SEQ)?.status) },
            { assertEquals(PENDING, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = BLOCKER_USER_SEQ, receiverUserSeq = BLOCKED_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "차단을 해제했던 사용자를 다시 차단하면 기존 차단 정보가 복구된다.")
    fun unblockedUserBlockAgainTest() {
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = userBlockCreateCommand
        )
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        val unblockedUserBlock = userBlockQueryRepository.findByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )

        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = command
        )

        val userBlock = userBlockQueryRepository.findByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        assertAll(
            { assertEquals(true, unblockedUserBlock?.deleted) },
            { assertEquals(unblockedUserBlock?.seq, userBlock?.seq) },
            { assertEquals(false, userBlock?.deleted) }
        )
    }

    @Test
    @DisplayName(value = "이미 차단한 사용자를 다시 차단하면 UserTypeException이 발생한다.")
    fun alreadyBlockedUserBlockTest() {
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = command
            )
        }

        assertEquals(ALREADY_BLOCKED_USER, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 사용자를 차단하면 UserTypeException이 발생한다.")
    fun missingUserBlockTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = MISSING_USER_SEQ)
        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = command
            )
        }

        assertEquals(USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "자기 자신을 차단하면 CommonException이 발생한다.")
    fun selfUserBlockTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKER_USER_SEQ)
        val exception = assertThrows<CommonException> {
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = command
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "차단을 해제하면 차단 정보가 삭제 상태로 저장되고 친구 관계는 그대로 유지된다.")
    fun userUnblockTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            targetUserSeq = BLOCKED_USER_SEQ
        )
        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = command
        )

        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            blockedUserSeq = BLOCKED_USER_SEQ
        )

        val userBlock = userBlockQueryRepository.findByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = BLOCKER_USER_SEQ,
            blockedUserSeq = BLOCKED_USER_SEQ
        )
        assertAll(
            { assertEquals(true, userBlock?.deleted) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = BLOCKER_USER_SEQ, target = BLOCKED_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = BLOCKED_USER_SEQ, target = BLOCKER_USER_SEQ)) }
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
        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKED_USER_SEQ),
            command = command
        )

        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.unblockUserByBlockedUserSeq(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                blockedUserSeq = BLOCKED_USER_SEQ
            )
        }

        val userBlock = userBlockQueryRepository.findByBlockerUserSeqAndBlockedUserSeq(
            blockerUserSeq = BLOCKED_USER_SEQ,
            blockedUserSeq = BLOCKER_USER_SEQ
        )
        assertAll(
            { assertEquals(USER_BLOCK_NOT_FOUND, exception.codeAndMessage) },
            { assertEquals(false, userBlock?.deleted) }
        )
    }

    @Test
    @DisplayName(value = "이미 해제한 차단을 다시 해제하면 UserTypeException이 발생한다.")
    fun unblockedUserUnblockAgainTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = command
        )
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            blockedUserSeq = BLOCKED_USER_SEQ
        )

        val exception = assertThrows<UserTypeException> {
            userBlockCommandService.unblockUserByBlockedUserSeq(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                blockedUserSeq = BLOCKED_USER_SEQ
            )
        }

        assertEquals(USER_BLOCK_NOT_FOUND, exception.codeAndMessage)
    }
}
