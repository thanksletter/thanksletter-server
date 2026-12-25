package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult.FRIEND
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_HANDLED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_RE_REQUEST_WAITING
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.notification.application.NotificationQueryUseCase
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserInvitationAutoFriendUpdateCommand
import com.thanksletter.domain.friend.FriendRequestStatus.ACCEPTED
import com.thanksletter.domain.friend.FriendRequestStatus.DECLINED
import com.thanksletter.domain.friend.FriendRequestStatus.PENDING
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity.Companion.RE_REQUEST_WAITING_DURATION
import com.thanksletter.storage.rdb.core.friend.entity.FriendRequestJpaEntity
import com.thanksletter.storage.rdb.core.friend.repository.FriendRequestCommandRepository
import java.time.Instant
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
import org.springframework.transaction.support.TransactionTemplate

@DisplayName(value = "[IntegrationTest] 친구 요청, 수락, 거절 통합 테스트")
internal class FriendRequestCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val REQUESTER_USER_SEQ = 1L
        private const val RECEIVER_USER_SEQ = 2L
        private const val MISSING_USER_SEQ = 99L
        private const val OTHER_USER_SEQ = 3L
        private const val MISSING_FRIEND_REQUEST_SEQ = 999L
        private const val NOTIFICATION_LIMIT = 10
        private val REQUESTED_AT: Instant = Instant.parse("2026-11-28T12:00:00Z")
    }

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendFacade: FriendFacade

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestQueryService: FriendRequestQueryUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var notificationQueryService: NotificationQueryUseCase

    @Autowired
    private lateinit var friendRequestCommandRepository: FriendRequestCommandRepository

    @Autowired
    private lateinit var transactionTemplate: TransactionTemplate

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = REQUESTER_USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = RECEIVER_USER_SEQ,
            nickname = "민서"
        )
    }

    @Test
    @DisplayName(value = "친구 요청을 보내면 대기 상태로 저장된다.")
    fun friendRequestCreateTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val result = friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(REQUESTED, result) },
            { assertEquals(PENDING, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "상대가 보낸 대기 중인 요청이 있으면 친구가 되고 상대의 요청은 수락 상태가 된다.")
    fun mutualFriendRequestTest() {
        val firstFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = firstFriendRequestCreateCommand
        )

        val secondFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val result = friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = secondFriendRequestCreateCommand
        )

        assertAll(
            { assertEquals(FRIEND, result) },
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)?.status) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구와 맞요청으로 다시 친구가 되면 기존 친구 관계가 복구된다.")
    fun deletedFriendMutualRequestTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            targetUserSeq = RECEIVER_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = RECEIVER_USER_SEQ,
            deletedAt = REQUESTED_AT.minus(RE_REQUEST_WAITING_DURATION)
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendDeleteCommand
        )
        val firstFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = firstFriendRequestCreateCommand
        )

        val secondFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = secondFriendRequestCreateCommand
        )

        assertAll(
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "거절당한 요청을 다시 보내면 FriendTypeException이 발생한다.")
    fun declinedFriendRequestResendTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        friendRequestCommandService.declineFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(FRIEND_REQUEST_ALREADY_SENT, exception.codeAndMessage) },
            { assertEquals(DECLINED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "요청받을 사용자를 차단했으면 CommonException이 발생한다.")
    fun blockedReceiverFriendRequestTest() {
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = RECEIVER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows<CommonException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = friendRequestCreateCommand
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertNull(friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "요청받을 사용자가 나를 차단했어도 친구 요청은 대기 상태로 저장된다.")
    fun blockedByReceiverFriendRequestTest() {
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = REQUESTER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendRequestCreateCommand
        )

        assertEquals(PENDING, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status)
    }

    @Test
    @DisplayName(value = "대기 중인 요청을 다시 보내면 FriendTypeException이 발생한다.")
    fun pendingFriendRequestResendTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = command
            )
        }

        assertEquals(FRIEND_REQUEST_ALREADY_SENT, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 친구인 사용자에게 요청하면 FriendTypeException이 발생한다.")
    fun alreadyFriendRequestTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            targetUserSeq = RECEIVER_USER_SEQ
        )

        val command = FriendRequestCreateCommand(
            receiverUserSeq = REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                command = command
            )
        }

        assertAll(
            { assertEquals(ALREADY_FRIEND, exception.codeAndMessage) },
            { assertNull(friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "친구를 삭제한 지 30분이 지나지 않아 다시 요청하면 FriendTypeException이 발생한다.")
    fun friendReRequestBeforeWaitingTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            targetUserSeq = RECEIVER_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = RECEIVER_USER_SEQ,
            deletedAt = REQUESTED_AT.minus(RE_REQUEST_WAITING_DURATION).plusSeconds(1)
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendDeleteCommand
        )

        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                command = friendRequestCreateCommand
            )
        }

        assertEquals(FRIEND_RE_REQUEST_WAITING, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구를 삭제한 지 30분이 되면 이전에 수락된 요청을 다시 보낼 수 있다.")
    fun friendReRequestAfterWaitingTest() {
        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendRequestCreateCommand
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = RECEIVER_USER_SEQ,
            deletedAt = REQUESTED_AT.minus(RE_REQUEST_WAITING_DURATION)
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendDeleteCommand
        )

        val result = friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendRequestCreateCommand
        )

        assertAll(
            { assertEquals(REQUESTED, result) },
            { assertEquals(PENDING, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "자기 자신에게 요청하면 CommonException이 발생한다.")
    fun selfFriendRequestTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows<CommonException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = command
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 사용자에게 요청하면 FriendTypeException이 발생한다.")
    fun missingUserFriendRequestTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = MISSING_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = command
            )
        }

        assertEquals(FRIEND_USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 친구 요청을 수락하면 요청은 수락 상태가 되고 친구 관계가 생성된다.")
    fun friendRequestAcceptTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!

        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        assertAll(
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구의 요청을 수락하면 기존 친구 관계가 복구된다.")
    fun deletedFriendRequestAcceptTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            targetUserSeq = RECEIVER_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = RECEIVER_USER_SEQ,
            deletedAt = REQUESTED_AT.minus(RE_REQUEST_WAITING_DURATION)
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendDeleteCommand
        )
        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendRequestCreateCommand
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!

        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        assertAll(
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "요청한 사용자를 차단한 뒤 수락하면 CommonException이 발생한다.")
    fun blockedRequesterFriendRequestAcceptTest() {
        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendRequestCreateCommand
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = REQUESTER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val exception = assertThrows<CommonException> {
            friendRequestCommandService.acceptFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                requesterUserSeq = REQUESTER_USER_SEQ,
                friendRequestSeq = friendRequestSeq
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(PENDING, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "나를 차단한 사용자가 보낸 요청을 수락하면 친구 관계가 생성된다.")
    fun blockerFriendRequestAcceptTest() {
        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = friendRequestCreateCommand
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = RECEIVER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = userBlockCreateCommand
        )

        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        assertAll(
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "받은 친구 요청을 거절하면 요청은 거절 상태가 되고 친구 관계는 생성되지 않는다.")
    fun friendRequestDeclineTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!

        friendRequestCommandService.declineFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        assertAll(
            { assertEquals(DECLINED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "요청을 보낸 사용자가 자신의 요청을 수락하면 CommonException이 발생한다.")
    fun requesterFriendRequestAcceptTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!

        val exception = assertThrows<CommonException> {
            friendRequestCommandService.acceptFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                requesterUserSeq = REQUESTER_USER_SEQ,
                friendRequestSeq = friendRequestSeq
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "요청을 받지 않은 사용자가 거절하면 CommonException이 발생한다.")
    fun otherUserFriendRequestDeclineTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!

        val exception = assertThrows<CommonException> {
            friendRequestCommandService.declineFriendRequest(
                tlUser = createThanksLetterUser(userSeq = OTHER_USER_SEQ),
                requesterUserSeq = REQUESTER_USER_SEQ,
                friendRequestSeq = friendRequestSeq
            )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 거절한 요청을 수락하면 FriendTypeException이 발생한다.")
    fun declinedFriendRequestAcceptTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        friendRequestCommandService.declineFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.acceptFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                requesterUserSeq = REQUESTER_USER_SEQ,
                friendRequestSeq = friendRequestSeq
            )
        }

        assertEquals(FRIEND_REQUEST_ALREADY_HANDLED, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 요청을 수락하면 FriendTypeException이 발생한다.")
    fun missingFriendRequestAcceptTest() {

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.acceptFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                requesterUserSeq = REQUESTER_USER_SEQ,
                friendRequestSeq = MISSING_FRIEND_REQUEST_SEQ
            )
        }

        assertEquals(FRIEND_REQUEST_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "요청을 보낸 사용자가 탈퇴한 뒤 수락하면 FriendTypeException이 발생한다.")
    fun withdrawnRequesterFriendRequestAcceptTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ))

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.acceptFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                requesterUserSeq = REQUESTER_USER_SEQ,
                friendRequestSeq = friendRequestSeq
            )
        }

        assertEquals(FRIEND_USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 요청을 수락하는 동시에 맞요청을 보내도 친구 관계는 하나만 생성된다.")
    fun concurrentAcceptAndMutualRequestTest() {
        val firstFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = firstFriendRequestCreateCommand
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!

        val secondFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    friendFacade.acceptFriendRequest(
                        tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                        friendRequestSeq = friendRequestSeq
                    )
                },
                {
                    friendRequestCommandService.createFriendRequest(
                        tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                        command = secondFriendRequestCreateCommand
                    )
                }
            )
        )

        assertAll(
            { assertTrue(results.any { it.isSuccess }) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) },
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "두 사용자가 동시에 서로 요청해도 양쪽 요청이 모두 대기 상태로 남지 않는다.")
    fun concurrentMutualFriendRequestTest() {
        val firstFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val secondFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    friendRequestCommandService.createFriendRequest(
                        tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                        command = firstFriendRequestCreateCommand
                    )
                },
                {
                    friendRequestCommandService.createFriendRequest(
                        tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                        command = secondFriendRequestCreateCommand
                    )
                }
            )
        )

        val statuses = listOf(
            friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status,
            friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)?.status
        )
        val bothPending = statuses.all { it == PENDING }
        val friendCreated = friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)
        assertAll(
            { assertTrue(results.any { it.isSuccess }) },
            { assertFalse(bothPending) },
            { assertEquals(results.all { it.isSuccess }, friendCreated) }
        )
    }

    @Test
    @DisplayName(value = "같은 요청의 수락과 거절을 동시에 처리해도 하나만 성공하고 처리 결과와 친구 관계가 일치한다.")
    fun concurrentFriendRequestAcceptAndDeclineTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val friendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        val tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ)

        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    friendRequestCommandService.acceptFriendRequest(
                        tlUser = tlUser,
                        requesterUserSeq = REQUESTER_USER_SEQ,
                        friendRequestSeq = friendRequestSeq
                    )
                },
                {
                    friendRequestCommandService.declineFriendRequest(
                        tlUser = tlUser,
                        requesterUserSeq = REQUESTER_USER_SEQ,
                        friendRequestSeq = friendRequestSeq
                    )
                }
            )
        )

        val accepted = results[0].isSuccess
        val status = if (accepted) ACCEPTED else DECLINED
        val exception = results.firstNotNullOf { it.exceptionOrNull() }
        assertAll(
            { assertEquals(1, results.count { it.isSuccess }) },
            { assertTrue(exception is LockTypeException || (exception as? FriendTypeException)?.codeAndMessage == FRIEND_REQUEST_ALREADY_HANDLED) },
            { assertEquals(status, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) },
            { assertEquals(accepted, friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크로 친구를 맺으면 양쪽 친구 관계가 생성되고 true를 반환한다.")
    fun shareLinkFriendCreateTest() {
        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        val cursor = Cursor(
            index = null,
            limit = NOTIFICATION_LIMIT
        )
        val notifications = notificationQueryService.findNotificationsByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )
        assertAll(
            { assertTrue(friendAdded) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) },
            { assertEquals(listOf(FRIEND_ADDED), notifications.map { it.type }) },
            { assertEquals(0L, notificationQueryService.countUnreadNotifications(tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ))) }
        )
    }

    @Test
    @DisplayName(value = "주인이 초대 링크 자동 친구를 꺼 두어도 공유 링크로 친구를 맺는다.")
    fun shareLinkFriendWithoutInvitationAutoFriendTest() {
        val command = UserInvitationAutoFriendUpdateCommand(invitationAutoFriend = false)
        userCommandService.updateInvitationAutoFriend(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = command
        )

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertTrue(friendAdded) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크로 친구를 맺으면 양쪽의 대기 중인 친구 요청이 수락 상태가 된다.")
    fun shareLinkFriendPendingRequestAcceptTest() {
        val firstFriendRequest = FriendRequestJpaEntity(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )
        val secondFriendRequest = FriendRequestJpaEntity(
            requesterUserSeq = RECEIVER_USER_SEQ,
            receiverUserSeq = REQUESTER_USER_SEQ
        )
        transactionTemplate.executeWithoutResult {
            friendRequestCommandRepository.save(friendRequest = firstFriendRequest)
            friendRequestCommandRepository.save(friendRequest = secondFriendRequest)
        }

        friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)?.status) },
            { assertEquals(ACCEPTED, friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)?.status) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구의 공유 링크면 친구 관계를 복구하지 않고 false를 반환한다.")
    fun shareLinkDeletedFriendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            targetUserSeq = RECEIVER_USER_SEQ
        )
        val command = FriendDeleteCommand(
            friendUserSeq = RECEIVER_USER_SEQ,
            deletedAt = REQUESTED_AT.minus(RE_REQUEST_WAITING_DURATION)
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )
        val notificationCount = notificationQueryService.countUnreadNotifications(tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ))

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) },
            { assertEquals(notificationCount, notificationQueryService.countUnreadNotifications(tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ))) }
        )
    }

    @Test
    @DisplayName(value = "이미 친구인 주인의 공유 링크면 false를 반환하고 알림을 생성하지 않는다.")
    fun shareLinkAlreadyFriendTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            targetUserSeq = RECEIVER_USER_SEQ
        )
        val notificationCount = notificationQueryService.countUnreadNotifications(tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ))

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertTrue(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) },
            { assertEquals(notificationCount, notificationQueryService.countUnreadNotifications(tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ))) }
        )
    }

    @Test
    @DisplayName(value = "내가 차단한 주인의 공유 링크면 친구를 맺지 않고 false를 반환한다.")
    fun shareLinkBlockedOwnerTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = RECEIVER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = command
        )

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "주인이 나를 차단했으면 친구를 맺지 않고 false를 반환한다.")
    fun shareLinkBlockedByOwnerTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = REQUESTER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = command
        )

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 주인의 공유 링크면 친구를 맺지 않고 false를 반환한다.")
    fun shareLinkWithdrawnOwnerTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ))

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "내 공유 링크면 친구를 맺지 않고 false를 반환한다.")
    fun shareLinkSelfTest() {
        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = REQUESTER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = REQUESTER_USER_SEQ, target = RECEIVER_USER_SEQ)) },
            { assertFalse(friendQueryService.existsActiveFriendBySourceAndTarget(source = RECEIVER_USER_SEQ, target = REQUESTER_USER_SEQ)) }
        )
    }
}
