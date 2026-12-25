package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.application.dto.command.UserFriendListVisibilityUpdateCommand
import com.thanksletter.app.core.user.application.dto.command.UserStatusMessageUpdateCommand
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 친구 목록, 다른 사용자 친구 목록 조회 통합 테스트")
internal class FriendQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val FIRST_FRIEND_USER_SEQ = 2L
        private const val SECOND_FRIEND_USER_SEQ = 3L
        private const val THIRD_FRIEND_USER_SEQ = 4L
        private const val PAGE_LIMIT = 2
        private const val STATUS_MESSAGE = "요즘 감사한 일이 많아요"
        private const val MEMO = "대학 동기"
        private const val RECEIVED_MEMO = "같은 팀 디자이너"
        private val DELETED_AT: Instant = Instant.parse("2026-11-28T12:00:00Z")
    }

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @BeforeEach
    fun setUp() {
        listOf(
            USER_SEQ to "지민",
            FIRST_FRIEND_USER_SEQ to "민서",
            SECOND_FRIEND_USER_SEQ to "서준",
            THIRD_FRIEND_USER_SEQ to "하윤"
        ).forEach { (userSeq, nickname) ->
            insertUserSocialAccount(
                userSeq = userSeq,
                nickname = nickname
            )
        }
    }

    @Test
    @DisplayName(value = "친구 목록을 조회하면 최근에 친구가 된 순서로 닉네임을 응답한다.")
    fun friendSummariesTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ, FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq }) },
            { assertEquals(listOf("서준", "민서"), friendSummaries.map { it.nickname }) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구와 탈퇴한 친구는 목록에 포함되지 않는다.")
    fun deletedAndWithdrawnFriendExclusionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        val command = FriendDeleteCommand(
            friendUserSeq = FIRST_FRIEND_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = THIRD_FRIEND_USER_SEQ
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = THIRD_FRIEND_USER_SEQ))

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "다음 페이지 정보를 전달하면 그보다 먼저 친구가 된 친구를 조회 개수만큼 조회한다.")
    fun friendSummariesCursorTest() {
        listOf(FIRST_FRIEND_USER_SEQ, SECOND_FRIEND_USER_SEQ, THIRD_FRIEND_USER_SEQ).forEach {
            friendRequestCommandService.createFriendDirectly(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                targetUserSeq = it
            )
        }
        val firstCursor = Cursor(
            index = null,
            limit = 1
        )
        val firstPage = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = firstCursor
        )

        val cursor = Cursor(
            index = firstPage.first().friendSeq,
            limit = 1
        )
        val secondPage = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(THIRD_FRIEND_USER_SEQ), firstPage.map { it.userSeq }) },
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ), secondPage.map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 친구는 내 목록에 포함되지 않는다.")
    fun otherUserFriendExclusionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertEquals(emptyList<Long>(), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "친구 목록을 공개한 사용자의 친구 목록을 조회할 수 있다.")
    fun publicFriendSummariesTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = cursor
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "친구 목록을 공개하지 않은 사용자의 친구 목록을 조회하면 CommonException이 발생한다.")
    fun privateFriendSummariesTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )
        val command = UserFriendListVisibilityUpdateCommand(friendListPublic = false)
        userCommandService.updateFriendListVisibility(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            command = command
        )

        val exception = assertThrows<CommonException> {
            friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )
        }

        assertEquals(FORBIDDEN, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "비공개여도 내 식별자로 조회하면 내 친구 목록을 응답한다.")
    fun privateMyFriendSummariesByUserSeqTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        val command = UserFriendListVisibilityUpdateCommand(friendListPublic = false)
        userCommandService.updateFriendListVisibility(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = USER_SEQ,
            cursor = cursor
        )

        assertEquals(listOf(FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 친구 목록을 조회하면 FriendTypeException이 발생한다.")
    fun withdrawnUserFriendSummariesTest() {
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ))

        val exception = assertThrows<FriendTypeException> {
            friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )
        }

        assertEquals(FRIEND_USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "나를 차단한 사용자의 친구 목록은 공개 설정대로 조회하고 나도 친구로 포함된다.")
    fun blockedByUserFriendSummariesTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            targetUserSeq = USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )
        val command = UserBlockCreateCommand(blockedUserSeq = USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = cursor
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ, USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "내가 차단한 사용자의 친구 목록을 조회하면 FriendTypeException이 발생한다.")
    fun blockedUserFriendSummariesTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = FIRST_FRIEND_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val exception = assertThrows<FriendTypeException> {
            val cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
            friendQueryService.findFriendSummariesByUserSeqAndCursor(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                userSeq = FIRST_FRIEND_USER_SEQ,
                cursor = cursor
            )
        }

        assertEquals(FRIEND_USER_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "내가 차단한 친구는 내 친구 목록에 포함되지 않는다.")
    fun blockedFriendExclusionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )
        val command = UserBlockCreateCommand(blockedUserSeq = FIRST_FRIEND_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "차단을 해제한 친구는 내 친구 목록에 다시 포함된다.")
    fun unblockedFriendInclusionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        val command = UserBlockCreateCommand(blockedUserSeq = FIRST_FRIEND_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            blockedUserSeq = FIRST_FRIEND_USER_SEQ
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "나를 차단한 친구의 내 친구 목록에서는 그 친구가 그대로 포함된다.")
    fun blockerFriendInclusionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        val command = UserBlockCreateCommand(blockedUserSeq = USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "내 친구 목록은 친구의 상태 메시지와 내가 작성한 메모를 응답하고 상대가 작성한 메모는 응답하지 않는다.")
    fun friendStatusMessageAndMemoTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )
        val userStatusMessageUpdateCommand = UserStatusMessageUpdateCommand(statusMessage = STATUS_MESSAGE)
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            command = userStatusMessageUpdateCommand
        )
        val firstFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = FIRST_FRIEND_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = firstFriendMemoUpdateCommand
        )
        val secondFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = USER_SEQ,
            memo = RECEIVED_MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = SECOND_FRIEND_USER_SEQ),
            command = secondFriendMemoUpdateCommand
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(null, STATUS_MESSAGE), friendSummaries.map { it.statusMessage }) },
            { assertEquals(listOf(null, MEMO), friendSummaries.map { it.memo }) }
        )
    }

    @Test
    @DisplayName(value = "내 식별자로 내 친구 목록을 조회해도 상태 메시지와 메모를 응답한다.")
    fun myFriendStatusMessageAndMemoByUserSeqTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FIRST_FRIEND_USER_SEQ
        )
        val userStatusMessageUpdateCommand = UserStatusMessageUpdateCommand(statusMessage = STATUS_MESSAGE)
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            command = userStatusMessageUpdateCommand
        )
        val friendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = FIRST_FRIEND_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = friendMemoUpdateCommand
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = USER_SEQ,
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(STATUS_MESSAGE), friendSummaries.map { it.statusMessage }) },
            { assertEquals(listOf(MEMO), friendSummaries.map { it.memo }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 친구 목록은 그 사용자가 작성한 메모와 친구의 상태 메시지를 응답하지 않는다.")
    fun otherUserFriendMemoExclusionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            targetUserSeq = USER_SEQ
        )
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            targetUserSeq = SECOND_FRIEND_USER_SEQ
        )
        val userStatusMessageUpdateCommand = UserStatusMessageUpdateCommand(statusMessage = STATUS_MESSAGE)
        userCommandService.updateStatusMessage(
            tlUser = createThanksLetterUser(userSeq = SECOND_FRIEND_USER_SEQ),
            command = userStatusMessageUpdateCommand
        )
        val firstFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            command = firstFriendMemoUpdateCommand
        )
        val secondFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = SECOND_FRIEND_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = FIRST_FRIEND_USER_SEQ),
            command = secondFriendMemoUpdateCommand
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ, USER_SEQ), friendSummaries.map { it.userSeq }) },
            { assertEquals(listOf(null, null), friendSummaries.map { it.memo }) },
            { assertEquals(listOf(null, null), friendSummaries.map { it.statusMessage }) }
        )
    }
}
