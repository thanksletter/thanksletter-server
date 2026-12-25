package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendRequestCreateCommand
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.modules.api.paging.Cursor
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 받은 친구 요청 목록 조회 통합 테스트")
internal class FriendRequestQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val RECEIVER_USER_SEQ = 1L
        private const val FIRST_REQUESTER_USER_SEQ = 2L
        private const val SECOND_REQUESTER_USER_SEQ = 3L
        private const val THIRD_REQUESTER_USER_SEQ = 4L
        private const val PAGE_LIMIT = 2
        private val REQUESTED_AT: Instant = Instant.parse("2026-11-28T12:00:00Z")
    }

    @Autowired
    private lateinit var friendRequestQueryService: FriendRequestQueryUseCase

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @BeforeEach
    fun setUp() {
        listOf(
            RECEIVER_USER_SEQ to "지민",
            FIRST_REQUESTER_USER_SEQ to "민서",
            SECOND_REQUESTER_USER_SEQ to "서준",
            THIRD_REQUESTER_USER_SEQ to "하윤"
        ).forEach { (userSeq, nickname) ->
            insertUserSocialAccount(
                userSeq = userSeq,
                nickname = nickname
            )
        }
    }

    @Test
    @DisplayName(value = "받은 친구 요청 목록을 조회하면 최근에 받은 대기 중인 요청을 닉네임과 함께 응답한다.")
    fun receivedFriendRequestSummariesTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        listOf(FIRST_REQUESTER_USER_SEQ, SECOND_REQUESTER_USER_SEQ).forEach {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = it),
                command = command
            )
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendRequests = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(SECOND_REQUESTER_USER_SEQ, FIRST_REQUESTER_USER_SEQ), friendRequests.map { it.userSeq }) },
            { assertEquals(listOf("서준", "민서"), friendRequests.map { it.nickname }) }
        )
    }

    @Test
    @DisplayName(value = "수락, 거절한 요청과 탈퇴한 사용자의 요청은 목록에 포함되지 않는다.")
    fun handledAndWithdrawnFriendRequestExclusionTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = FIRST_REQUESTER_USER_SEQ),
            command = command
        )
        val acceptedFriendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = FIRST_REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = FIRST_REQUESTER_USER_SEQ,
            friendRequestSeq = acceptedFriendRequestSeq
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = SECOND_REQUESTER_USER_SEQ),
            command = command
        )
        val declinedFriendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = SECOND_REQUESTER_USER_SEQ,
            receiverUserSeq = RECEIVER_USER_SEQ
        )!!.seq!!
        friendRequestCommandService.declineFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            requesterUserSeq = SECOND_REQUESTER_USER_SEQ,
            friendRequestSeq = declinedFriendRequestSeq
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = THIRD_REQUESTER_USER_SEQ),
            command = command
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = THIRD_REQUESTER_USER_SEQ))

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendRequests = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(emptyList<Long>(), friendRequests.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "내가 보낸 요청은 받은 요청 목록에 포함되지 않는다.")
    fun sentFriendRequestExclusionTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = FIRST_REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendRequests = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(emptyList<Long>(), friendRequests.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "다음 페이지 값을 전달하면 그보다 먼저 받은 요청을 응답한다.")
    fun receivedFriendRequestSummariesIndexTest() {
        val command = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        listOf(FIRST_REQUESTER_USER_SEQ, SECOND_REQUESTER_USER_SEQ, THIRD_REQUESTER_USER_SEQ).forEach {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = it),
                command = command
            )
        }
        val firstCursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val firstPage = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = firstCursor
        )

        val cursor = Cursor(
            index = firstPage.last().friendRequestSeq,
            limit = PAGE_LIMIT
        )
        val secondPage = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(THIRD_REQUESTER_USER_SEQ, SECOND_REQUESTER_USER_SEQ), firstPage.map { it.userSeq }) },
            { assertEquals(listOf(FIRST_REQUESTER_USER_SEQ), secondPage.map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "내가 차단한 사용자의 요청은 받은 요청 목록에 포함되지 않는다.")
    fun blockedRequesterFriendRequestExclusionTest() {
        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        listOf(FIRST_REQUESTER_USER_SEQ, SECOND_REQUESTER_USER_SEQ).forEach {
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = it),
                command = friendRequestCreateCommand
            )
        }
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = FIRST_REQUESTER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = userBlockCreateCommand
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendRequests = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(SECOND_REQUESTER_USER_SEQ), friendRequests.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "차단을 해제한 사용자의 요청은 받은 요청 목록에 다시 포함된다.")
    fun unblockedRequesterFriendRequestInclusionTest() {
        val friendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = RECEIVER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = FIRST_REQUESTER_USER_SEQ),
            command = friendRequestCreateCommand
        )
        val userBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = FIRST_REQUESTER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = userBlockCreateCommand
        )
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            blockedUserSeq = FIRST_REQUESTER_USER_SEQ
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendRequests = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(FIRST_REQUESTER_USER_SEQ), friendRequests.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "보낸 친구 요청 목록을 조회하면 최근에 보낸 대기 중인 요청을 받은 사용자의 닉네임과 함께 응답한다.")
    fun sentFriendRequestSummariesTest() {
        listOf(FIRST_REQUESTER_USER_SEQ, SECOND_REQUESTER_USER_SEQ).forEach {
            val command = FriendRequestCreateCommand(
                receiverUserSeq = it,
                requestedAt = REQUESTED_AT
            )
            friendRequestCommandService.createFriendRequest(
                tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
                command = command
            )
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendRequests = friendRequestQueryService.findSentFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(SECOND_REQUESTER_USER_SEQ, FIRST_REQUESTER_USER_SEQ), friendRequests.map { it.userSeq }) },
            { assertEquals(listOf("서준", "민서"), friendRequests.map { it.nickname }) }
        )
    }

    @Test
    @DisplayName(value = "수락, 거절한 요청과 탈퇴한 사용자에게 보낸 요청은 보낸 요청 목록에 포함되지 않는다.")
    fun handledAndWithdrawnSentFriendRequestExclusionTest() {
        val firstFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = FIRST_REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = firstFriendRequestCreateCommand
        )
        val acceptedFriendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = RECEIVER_USER_SEQ,
            receiverUserSeq = FIRST_REQUESTER_USER_SEQ
        )!!.seq!!
        friendRequestCommandService.acceptFriendRequest(
            tlUser = createThanksLetterUser(userSeq = FIRST_REQUESTER_USER_SEQ),
            requesterUserSeq = RECEIVER_USER_SEQ,
            friendRequestSeq = acceptedFriendRequestSeq
        )
        val secondFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = SECOND_REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = secondFriendRequestCreateCommand
        )
        val declinedFriendRequestSeq = friendRequestQueryService.findFriendRequestByRequesterUserSeqAndReceiverUserSeq(
            requesterUserSeq = RECEIVER_USER_SEQ,
            receiverUserSeq = SECOND_REQUESTER_USER_SEQ
        )!!.seq!!
        friendRequestCommandService.declineFriendRequest(
            tlUser = createThanksLetterUser(userSeq = SECOND_REQUESTER_USER_SEQ),
            requesterUserSeq = RECEIVER_USER_SEQ,
            friendRequestSeq = declinedFriendRequestSeq
        )
        val thirdFriendRequestCreateCommand = FriendRequestCreateCommand(
            receiverUserSeq = THIRD_REQUESTER_USER_SEQ,
            requestedAt = REQUESTED_AT
        )
        friendRequestCommandService.createFriendRequest(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            command = thirdFriendRequestCreateCommand
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = THIRD_REQUESTER_USER_SEQ))

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendRequests = friendRequestQueryService.findSentFriendRequestSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = RECEIVER_USER_SEQ),
            cursor = cursor
        )

        assertTrue(friendRequests.isEmpty())
    }
}
