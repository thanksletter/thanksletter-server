package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.FRIEND
import com.thanksletter.app.core.friend.application.dto.FriendRequestResult.REQUESTED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.ALREADY_FRIEND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_HANDLED
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_ALREADY_SENT
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_REQUEST_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_RE_REQUEST_WAITING
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.domain.friend.FriendRequestStatus.ACCEPTED
import com.thanksletter.domain.friend.FriendRequestStatus.DECLINED
import com.thanksletter.domain.friend.FriendRequestStatus.PENDING
import com.thanksletter.domain.notification.NotificationType.FRIEND_ADDED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.lock.exception.LockTypeException
import com.thanksletter.storage.rdb.core.friend.entity.FriendJpaEntity.Companion.RE_REQUEST_WAITING_DURATION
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

@DisplayName(value = "[IntegrationTest] 친구 요청, 수락, 거절 통합 테스트")
internal class FriendRequestCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val REQUESTER_USER_SEQ = 1L
        private const val RECEIVER_USER_SEQ = 2L
        private const val MISSING_USER_SEQ = 99L
        private const val OTHER_USER_SEQ = 3L
        private const val MISSING_FRIEND_REQUEST_SEQ = 999L
        private val REQUESTED_AT: Instant = Instant.parse("2026-11-28T12:00:00Z")
    }

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendFacade: FriendFacade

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
        val result = friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = FriendRequestCreateCommand(
                receiverUserSeq = RECEIVER_USER_SEQ,
                requestedAt = REQUESTED_AT
            )
        )

        assertAll(
            { assertEquals(REQUESTED, result) },
            { assertEquals(PENDING.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) },
            { assertTrue(findFriendRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "상대가 보낸 대기 중인 요청이 있으면 친구가 되고 상대의 요청은 수락 상태가 된다.")
    fun mutualFriendRequestTest() {
        insertFriendRequest(
            requesterUserSeq = RECEIVER_USER_SEQ,
            receiverUserSeq = REQUESTER_USER_SEQ,
            status = PENDING.name
        )

        val result = friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = FriendRequestCreateCommand(
                receiverUserSeq = RECEIVER_USER_SEQ,
                requestedAt = REQUESTED_AT
            )
        )

        val friends = findFriendRows()
        assertAll(
            { assertEquals(FRIEND, result) },
            { assertEquals(ACCEPTED.name, findFriendRequestStatus(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)) },
            { assertEquals(2, friends.size) },
            { assertEquals(listOf(REQUESTER_USER_SEQ, RECEIVER_USER_SEQ), friends.map { it["source_seq"] }) },
            { assertEquals(listOf(RECEIVER_USER_SEQ, REQUESTER_USER_SEQ), friends.map { it["target_seq"] }) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구와 맞요청으로 다시 친구가 되면 기존 친구 관계가 복구된다.")
    fun deletedFriendMutualRequestTest() {
        insertFriends(
            source = REQUESTER_USER_SEQ,
            target = RECEIVER_USER_SEQ,
            deleted = true
        )
        insertFriendRequest(
            requesterUserSeq = RECEIVER_USER_SEQ,
            receiverUserSeq = REQUESTER_USER_SEQ,
            status = PENDING.name
        )

        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = FriendRequestCreateCommand(
                receiverUserSeq = RECEIVER_USER_SEQ,
                requestedAt = REQUESTED_AT
            )
        )

        val friends = findFriendRows()
        assertAll(
            { assertEquals(2, friends.size) },
            { assertTrue(friends.none { it["deleted"] as Boolean }) }
        )
    }

    @Test
    @DisplayName(value = "거절당한 요청을 다시 보내면 FriendTypeException이 발생한다.")
    fun declinedFriendRequestResendTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = DECLINED.name
        )

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = FriendRequestCreateCommand(
                    receiverUserSeq = RECEIVER_USER_SEQ,
                    requestedAt = REQUESTED_AT
                )
            )
        }

        assertAll(
            { assertEquals(FRIEND_REQUEST_ALREADY_SENT, exception.codeAndMessage) },
            { assertEquals(DECLINED.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "요청받을 사용자를 차단했으면 CommonException이 발생한다.")
    fun blockedReceiverFriendRequestTest() {
        insertUserBlock(
            blockerUserSeq = REQUESTER_USER_SEQ,
            blockedUserSeq = RECEIVER_USER_SEQ
        )

        val exception = assertThrows<CommonException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = FriendRequestCreateCommand(
                    receiverUserSeq = RECEIVER_USER_SEQ,
                    requestedAt = REQUESTED_AT
                )
            )
        }

        assertAll(
            { assertEquals(FORBIDDEN, exception.codeAndMessage) },
            { assertEquals(null, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "요청받을 사용자가 나를 차단했어도 친구 요청은 대기 상태로 저장된다.")
    fun blockedByReceiverFriendRequestTest() {
        insertUserBlock(
            blockerUserSeq = RECEIVER_USER_SEQ,
            blockedUserSeq = REQUESTER_USER_SEQ
        )

        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = FriendRequestCreateCommand(
                receiverUserSeq = RECEIVER_USER_SEQ,
                requestedAt = REQUESTED_AT
            )
        )

        assertEquals(PENDING.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ))
    }

    @Test
    @DisplayName(value = "대기 중인 요청을 다시 보내면 FriendTypeException이 발생한다.")
    fun pendingFriendRequestResendTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = FriendRequestCreateCommand(
                    receiverUserSeq = RECEIVER_USER_SEQ,
                    requestedAt = REQUESTED_AT
                )
            )
        }

        assertEquals(FRIEND_REQUEST_ALREADY_SENT, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 친구인 사용자에게 요청하면 FriendTypeException이 발생한다.")
    fun alreadyFriendRequestTest() {
        insertFriends(
            source = REQUESTER_USER_SEQ,
            target = RECEIVER_USER_SEQ,
            deleted = false
        )

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                command = FriendRequestCreateCommand(
                    receiverUserSeq = REQUESTER_USER_SEQ,
                    requestedAt = REQUESTED_AT
                )
            )
        }

        assertAll(
            { assertEquals(ALREADY_FRIEND, exception.codeAndMessage) },
            { assertEquals(null, findFriendRequestStatus(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "친구를 삭제한 지 30분이 지나지 않아 다시 요청하면 FriendTypeException이 발생한다.")
    fun friendReRequestBeforeWaitingTest() {
        insertFriends(
            source = REQUESTER_USER_SEQ,
            target = RECEIVER_USER_SEQ,
            deleted = true
        )
        updateFriendDeletedAt(deletedAt = LocalDateTime.ofInstant(REQUESTED_AT.minus(RE_REQUEST_WAITING_DURATION).plusSeconds(1), UTC))

        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                command = FriendRequestCreateCommand(
                    receiverUserSeq = REQUESTER_USER_SEQ,
                    requestedAt = REQUESTED_AT
                )
            )
        }

        assertEquals(FRIEND_RE_REQUEST_WAITING, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구를 삭제한 지 30분이 되면 이전에 수락된 요청을 다시 보낼 수 있다.")
    fun friendReRequestAfterWaitingTest() {
        insertFriends(
            source = REQUESTER_USER_SEQ,
            target = RECEIVER_USER_SEQ,
            deleted = true
        )
        updateFriendDeletedAt(deletedAt = LocalDateTime.ofInstant(REQUESTED_AT.minus(RE_REQUEST_WAITING_DURATION), UTC))
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = ACCEPTED.name
        )

        val result = friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            command = FriendRequestCreateCommand(
                receiverUserSeq = RECEIVER_USER_SEQ,
                requestedAt = REQUESTED_AT
            )
        )

        assertAll(
            { assertEquals(REQUESTED, result) },
            { assertEquals(PENDING.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "자기 자신에게 요청하면 CommonException이 발생한다.")
    fun selfFriendRequestTest() {
        val exception = assertThrows<CommonException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = FriendRequestCreateCommand(
                    receiverUserSeq = REQUESTER_USER_SEQ,
                    requestedAt = REQUESTED_AT
                )
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 사용자에게 요청하면 FriendTypeException이 발생한다.")
    fun missingUserFriendRequestTest() {
        val exception = assertThrows<FriendTypeException> {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                command = FriendRequestCreateCommand(
                    receiverUserSeq = MISSING_USER_SEQ,
                    requestedAt = REQUESTED_AT
                )
            )
        }

        assertEquals(FRIEND_USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "받은 친구 요청을 수락하면 요청은 수락 상태가 되고 친구 관계가 생성된다.")
    fun friendRequestAcceptTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )

        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        val friends = findFriendRows()
        assertAll(
            { assertEquals(ACCEPTED.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) },
            { assertEquals(2, friends.size) },
            { assertTrue(friends.none { it["deleted"] as Boolean }) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구의 요청을 수락하면 기존 친구 관계가 복구된다.")
    fun deletedFriendRequestAcceptTest() {
        insertFriends(
            source = REQUESTER_USER_SEQ,
            target = RECEIVER_USER_SEQ,
            deleted = true
        )
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )

        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        val friends = findFriendRows()
        assertAll(
            { assertEquals(2, friends.size) },
            { assertTrue(friends.none { it["deleted"] as Boolean }) }
        )
    }

    @Test
    @DisplayName(value = "요청한 사용자를 차단한 뒤 수락하면 CommonException이 발생한다.")
    fun blockedRequesterFriendRequestAcceptTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )
        insertUserBlock(
            blockerUserSeq = RECEIVER_USER_SEQ,
            blockedUserSeq = REQUESTER_USER_SEQ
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
            { assertEquals(PENDING.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) },
            { assertTrue(findFriendRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "나를 차단한 사용자가 보낸 요청을 수락하면 친구 관계가 생성된다.")
    fun blockerFriendRequestAcceptTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )
        insertUserBlock(
            blockerUserSeq = REQUESTER_USER_SEQ,
            blockedUserSeq = RECEIVER_USER_SEQ
        )

        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        assertAll(
            { assertEquals(ACCEPTED.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) },
            { assertEquals(2, findFriendRows().size) }
        )
    }

    @Test
    @DisplayName(value = "받은 친구 요청을 거절하면 요청은 거절 상태가 되고 친구 관계는 생성되지 않는다.")
    fun friendRequestDeclineTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )

        friendRequestCommandService.declineFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = REQUESTER_USER_SEQ,
            friendRequestSeq = friendRequestSeq
        )

        assertAll(
            { assertEquals(DECLINED.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) },
            { assertTrue(findFriendRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "요청을 보낸 사용자가 자신의 요청을 수락하면 CommonException이 발생한다.")
    fun requesterFriendRequestAcceptTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )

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
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )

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
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = DECLINED.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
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
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )
        updateUserDeleted(userSeq = REQUESTER_USER_SEQ)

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
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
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
                    friendFacade.createFriendRequest(
                        tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                        command = FriendRequestCreateCommand(
                            receiverUserSeq = REQUESTER_USER_SEQ,
                            requestedAt = REQUESTED_AT
                        )
                    )
                }
            )
        )

        assertAll(
            { assertTrue(results.any { it.isSuccess }) },
            { assertEquals(2, findFriendRows().size) },
            { assertEquals(ACCEPTED.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "두 사용자가 동시에 서로 요청해도 양쪽 요청이 모두 대기 상태로 남지 않는다.")
    fun concurrentMutualFriendRequestTest() {
        val results = ConcurrencyExecutor.run(
            tasks = listOf(
                {
                    friendFacade.createFriendRequest(
                        tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
                        command = FriendRequestCreateCommand(
                            receiverUserSeq = RECEIVER_USER_SEQ,
                            requestedAt = REQUESTED_AT
                        )
                    )
                },
                {
                    friendFacade.createFriendRequest(
                        tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                        command = FriendRequestCreateCommand(
                            receiverUserSeq = REQUESTER_USER_SEQ,
                            requestedAt = REQUESTED_AT
                        )
                    )
                }
            )
        )

        val statuses = listOf(
            findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ),
            findFriendRequestStatus(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)
        )
        val bothPending = statuses.all { it == PENDING.name }
        val friendCreated = findFriendRows().size == 2
        assertAll(
            { assertTrue(results.any { it.isSuccess }) },
            { assertFalse(bothPending) },
            { assertEquals(results.all { it.isSuccess }, friendCreated) }
        )
    }

    @Test
    @DisplayName(value = "같은 요청의 수락과 거절을 동시에 처리해도 하나만 성공하고 처리 결과와 친구 관계가 일치한다.")
    fun concurrentFriendRequestAcceptAndDeclineTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        val friendRequestSeq = findFriendRequestSeq(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )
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
            { assertEquals(status.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) },
            { assertEquals(accepted, findFriendRows().isNotEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크로 친구를 맺으면 양쪽 친구 관계가 생성되고 true를 반환한다.")
    fun shareLinkFriendCreateTest() {
        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        val friends = findFriendRows()
        assertAll(
            { assertTrue(friendAdded) },
            { assertEquals(listOf(REQUESTER_USER_SEQ, RECEIVER_USER_SEQ), friends.map { it["source_seq"] }) },
            { assertEquals(listOf(RECEIVER_USER_SEQ, REQUESTER_USER_SEQ), friends.map { it["target_seq"] }) },
            { assertEquals(listOf(RECEIVER_USER_SEQ to FRIEND_ADDED.name), findNotificationUserSeqAndTypes()) }
        )
    }

    @Test
    @DisplayName(value = "주인이 초대 링크 자동 친구를 꺼 두어도 공유 링크로 친구를 맺는다.")
    fun shareLinkFriendWithoutInvitationAutoFriendTest() {
        updateUserInvitationAutoFriendOff(userSeq = RECEIVER_USER_SEQ)

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertTrue(friendAdded) },
            { assertEquals(2, findFriendRows().size) }
        )
    }

    @Test
    @DisplayName(value = "공유 링크로 친구를 맺으면 양쪽의 대기 중인 친구 요청이 수락 상태가 된다.")
    fun shareLinkFriendPendingRequestAcceptTest() {
        insertFriendRequest(
            requesterUserSeq = REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ,
            status = PENDING.name
        )
        insertFriendRequest(
            requesterUserSeq = RECEIVER_USER_SEQ,
            receiverUserSeq = REQUESTER_USER_SEQ,
            status = PENDING.name
        )

        friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertEquals(ACCEPTED.name, findFriendRequestStatus(requesterUserSeq = REQUESTER_USER_SEQ, receiverUserSeq = RECEIVER_USER_SEQ)) },
            { assertEquals(ACCEPTED.name, findFriendRequestStatus(requesterUserSeq = RECEIVER_USER_SEQ, receiverUserSeq = REQUESTER_USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구의 공유 링크면 친구 관계를 복구하지 않고 false를 반환한다.")
    fun shareLinkDeletedFriendTest() {
        insertFriends(
            source = REQUESTER_USER_SEQ,
            target = RECEIVER_USER_SEQ,
            deleted = true
        )

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        val friends = findFriendRows()
        assertAll(
            { assertFalse(friendAdded) },
            { assertEquals(2, friends.size) },
            { assertTrue(friends.all { it["deleted"] as Boolean }) },
            { assertTrue(findNotificationUserSeqAndTypes().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "이미 친구인 주인의 공유 링크면 false를 반환하고 알림을 생성하지 않는다.")
    fun shareLinkAlreadyFriendTest() {
        insertFriends(
            source = REQUESTER_USER_SEQ,
            target = RECEIVER_USER_SEQ,
            deleted = false
        )

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertEquals(2, findFriendRows().size) },
            { assertTrue(findNotificationUserSeqAndTypes().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "내가 차단한 주인의 공유 링크면 친구를 맺지 않고 false를 반환한다.")
    fun shareLinkBlockedOwnerTest() {
        insertUserBlock(
            blockerUserSeq = REQUESTER_USER_SEQ,
            blockedUserSeq = RECEIVER_USER_SEQ
        )

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertTrue(findFriendRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "주인이 나를 차단했으면 친구를 맺지 않고 false를 반환한다.")
    fun shareLinkBlockedByOwnerTest() {
        insertUserBlock(
            blockerUserSeq = RECEIVER_USER_SEQ,
            blockedUserSeq = REQUESTER_USER_SEQ
        )

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertTrue(findFriendRows().isEmpty()) }
        )
    }

    @Test
    @DisplayName(value = "탈퇴한 주인의 공유 링크면 친구를 맺지 않고 false를 반환한다.")
    fun shareLinkWithdrawnOwnerTest() {
        updateUserDeleted(userSeq = RECEIVER_USER_SEQ)

        val friendAdded = friendRequestCommandService.createFriendByShareLink(
            tlUser = createThanksLetterUser(userSeq = REQUESTER_USER_SEQ),
            ownerUserSeq = RECEIVER_USER_SEQ
        )

        assertAll(
            { assertFalse(friendAdded) },
            { assertTrue(findFriendRows().isEmpty()) }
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
            { assertTrue(findFriendRows().isEmpty()) }
        )
    }

    private fun findNotificationUserSeqAndTypes(): List<Pair<Any?, Any?>> {
        return jdbcTemplate.queryForList("SELECT user_seq, notification_type FROM notification ORDER BY seq")
            .map { it["user_seq"] to it["notification_type"] }
    }
}
