package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.dto.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.lock.exception.LockTypeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.util.concurrent.CompletableFuture
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.redisson.api.RedissonClient
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 친구 삭제, 친구 메모 통합 테스트")
internal class FriendCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val FRIEND_USER_SEQ = 2L
        private const val MEMO = "대학 동기"
        private const val FRIEND_LOCK_KEY = "lock:friend:$USER_SEQ:$FRIEND_USER_SEQ"
        private val DELETED_AT: Instant = Instant.parse("2026-11-28T12:00:00.123456Z")
    }

    @Autowired
    private lateinit var friendCommandService: FriendCommandUseCase

    @Autowired
    private lateinit var friendFacade: FriendFacade

    @Autowired
    private lateinit var redissonClient: RedissonClient

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @Autowired
    private lateinit var friendRequestCommandService: FriendRequestCommandUseCase

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

    @BeforeEach
    fun setUp() {
        insertUserSocialAccount(
            userSeq = USER_SEQ,
            nickname = "지민"
        )
        insertUserSocialAccount(
            userSeq = FRIEND_USER_SEQ,
            nickname = "민서"
        )
    }

    @Test
    @DisplayName(value = "친구를 삭제하면 양방향 친구 관계가 모두 삭제 상태로 저장되고 삭제 시각이 마이크로초까지 저장된다.")
    fun friendDeleteTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )

        val command = FriendDeleteCommand(
            friendUserSeq = USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            command = command
        )

        val friend = friendQueryService.findFriendBySourceAndTarget(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ
        )!!
        val reverseFriend = friendQueryService.findFriendBySourceAndTarget(
            source = FRIEND_USER_SEQ,
            target = USER_SEQ
        )!!
        assertAll(
            { assertTrue(friend.deleted) },
            { assertTrue(reverseFriend.deleted) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), friend.deletedAt) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), reverseFriend.deletedAt) }
        )
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자를 삭제하면 FriendTypeException이 발생한다.")
    fun notFriendDeleteTest() {
        val command = FriendDeleteCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.deleteFriend(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 삭제한 친구를 다시 삭제하면 FriendTypeException이 발생한다.")
    fun deletedFriendDeleteTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val command = FriendDeleteCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        val exception = assertThrows<FriendTypeException> {
            friendCommandService.deleteFriend(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "자기 자신을 삭제하면 CommonException이 발생한다.")
    fun selfFriendDeleteTest() {
        val command = FriendDeleteCommand(
            friendUserSeq = USER_SEQ,
            deletedAt = DELETED_AT
        )
        val exception = assertThrows<CommonException> {
            friendCommandService.deleteFriend(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구 메모를 저장하면 내 친구 관계에만 저장되고 상대의 친구 관계에는 저장되지 않는다.")
    fun friendMemoUpdateTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )

        val command = FriendMemoUpdateCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = command
        )

        assertAll(
            { assertEquals(MEMO, friendQueryService.findFriendBySourceAndTarget(source = USER_SEQ, target = FRIEND_USER_SEQ)!!.memo) },
            { assertNull(friendQueryService.findFriendBySourceAndTarget(source = FRIEND_USER_SEQ, target = USER_SEQ)!!.memo) }
        )
    }

    @Test
    @DisplayName(value = "친구 메모를 삭제하면 내 메모만 비워지고 상대가 작성한 메모는 유지된다.")
    fun friendMemoDeleteTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val firstFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = firstFriendMemoUpdateCommand
        )
        val secondFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            command = secondFriendMemoUpdateCommand
        )

        friendCommandService.deleteFriendMemoByFriendUserSeq(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            friendUserSeq = FRIEND_USER_SEQ
        )

        assertAll(
            { assertNull(friendQueryService.findFriendBySourceAndTarget(source = USER_SEQ, target = FRIEND_USER_SEQ)!!.memo) },
            { assertEquals(MEMO, friendQueryService.findFriendBySourceAndTarget(source = FRIEND_USER_SEQ, target = USER_SEQ)!!.memo) }
        )
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자의 메모를 저장하면 FriendTypeException이 발생한다.")
    fun notFriendMemoUpdateTest() {
        val command = FriendMemoUpdateCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            memo = MEMO
        )
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.updateFriendMemo(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제한 친구의 메모를 저장하면 FriendTypeException이 발생한다.")
    fun deletedFriendMemoUpdateTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = friendDeleteCommand
        )

        val friendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            memo = MEMO
        )
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.updateFriendMemo(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = friendMemoUpdateCommand
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "탈퇴한 친구의 메모를 저장하면 FriendTypeException이 발생한다.")
    fun withdrawnFriendMemoUpdateTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ))

        val command = FriendMemoUpdateCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            memo = MEMO
        )
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.updateFriendMemo(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = command
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자의 메모를 삭제하면 FriendTypeException이 발생한다.")
    fun notFriendMemoDeleteTest() {
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.deleteFriendMemoByFriendUserSeq(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                friendUserSeq = FRIEND_USER_SEQ
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "두 사용자의 친구 관계를 변경하는 동안에는 어느 쪽이 메모 저장이나 친구 삭제를 요청해도 LockTypeException이 발생한다.")
    fun friendLockTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val lock = redissonClient.getLock(FRIEND_LOCK_KEY)
        lock.lock()

        val results = try {
            val friendMemoUpdateCommand = FriendMemoUpdateCommand(
                friendUserSeq = FRIEND_USER_SEQ,
                memo = MEMO
            )
            val friendDeleteCommand = FriendDeleteCommand(
                friendUserSeq = USER_SEQ,
                deletedAt = DELETED_AT
            )
            CompletableFuture.supplyAsync {
                listOf(
                    runCatching {
                        friendFacade.updateFriendMemo(
                            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                            command = friendMemoUpdateCommand
                        )
                    },
                    runCatching {
                        friendFacade.deleteFriend(
                            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                            command = friendDeleteCommand
                        )
                    }
                )
            }.get()
        } finally {
            lock.unlock()
        }

        assertTrue(results.all { it.exceptionOrNull() is LockTypeException })
    }

    @Test
    @DisplayName(value = "친구를 삭제하면 서로 작성한 메모가 모두 삭제된다.")
    fun friendDeleteMemoDeletionTest() {
        friendRequestCommandService.createFriendDirectly(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            targetUserSeq = FRIEND_USER_SEQ
        )
        val firstFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = firstFriendMemoUpdateCommand
        )
        val secondFriendMemoUpdateCommand = FriendMemoUpdateCommand(
            friendUserSeq = USER_SEQ,
            memo = MEMO
        )
        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            command = secondFriendMemoUpdateCommand
        )

        val friendDeleteCommand = FriendDeleteCommand(
            friendUserSeq = FRIEND_USER_SEQ,
            deletedAt = DELETED_AT
        )
        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = friendDeleteCommand
        )

        assertAll(
            { assertNull(friendQueryService.findFriendBySourceAndTarget(source = USER_SEQ, target = FRIEND_USER_SEQ)!!.memo) },
            { assertNull(friendQueryService.findFriendBySourceAndTarget(source = FRIEND_USER_SEQ, target = USER_SEQ)!!.memo) }
        )
    }
}
