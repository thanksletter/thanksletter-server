package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.application.command.FriendMemoUpdateCommand
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.app.core.friend.facade.FriendFacade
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
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )

        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
            command = FriendDeleteCommand(
                friendUserSeq = USER_SEQ,
                deletedAt = DELETED_AT
            )
        )

        assertAll(
            { assertTrue(findFriendRows().all { it["deleted"] as Boolean }) },
            { assertEquals(LocalDateTime.ofInstant(DELETED_AT, UTC), findFriendDeletedAt()) }
        )
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자를 삭제하면 FriendTypeException이 발생한다.")
    fun notFriendDeleteTest() {
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.deleteFriend(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = FriendDeleteCommand(
                    friendUserSeq = FRIEND_USER_SEQ,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "이미 삭제한 친구를 다시 삭제하면 FriendTypeException이 발생한다.")
    fun deletedFriendDeleteTest() {
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<FriendTypeException> {
            friendCommandService.deleteFriend(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = FriendDeleteCommand(
                    friendUserSeq = FRIEND_USER_SEQ,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "자기 자신을 삭제하면 CommonException이 발생한다.")
    fun selfFriendDeleteTest() {
        val exception = assertThrows<CommonException> {
            friendCommandService.deleteFriend(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = FriendDeleteCommand(
                    friendUserSeq = USER_SEQ,
                    deletedAt = DELETED_AT
                )
            )
        }

        assertEquals(BAD_REQUEST, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "친구 메모를 저장하면 내 친구 관계에만 저장되고 상대의 친구 관계에는 저장되지 않는다.")
    fun friendMemoUpdateTest() {
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )

        friendCommandService.updateFriendMemo(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = FriendMemoUpdateCommand(
                friendUserSeq = FRIEND_USER_SEQ,
                memo = MEMO
            )
        )

        assertAll(
            { assertEquals(MEMO, findFriendMemo(source = USER_SEQ, target = FRIEND_USER_SEQ)) },
            { assertNull(findFriendMemo(source = FRIEND_USER_SEQ, target = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "친구 메모를 삭제하면 내 메모만 비워지고 상대가 작성한 메모는 유지된다.")
    fun friendMemoDeleteTest() {
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )
        updateFriendMemo(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            memo = MEMO
        )
        updateFriendMemo(
            source = FRIEND_USER_SEQ,
            target = USER_SEQ,
            memo = MEMO
        )

        friendCommandService.deleteFriendMemoByFriendUserSeq(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            friendUserSeq = FRIEND_USER_SEQ
        )

        assertAll(
            { assertNull(findFriendMemo(source = USER_SEQ, target = FRIEND_USER_SEQ)) },
            { assertEquals(MEMO, findFriendMemo(source = FRIEND_USER_SEQ, target = USER_SEQ)) }
        )
    }

    @Test
    @DisplayName(value = "친구가 아닌 사용자의 메모를 저장하면 FriendTypeException이 발생한다.")
    fun notFriendMemoUpdateTest() {
        val exception = assertThrows<FriendTypeException> {
            friendCommandService.updateFriendMemo(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = FriendMemoUpdateCommand(
                    friendUserSeq = FRIEND_USER_SEQ,
                    memo = MEMO
                )
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "삭제한 친구의 메모를 저장하면 FriendTypeException이 발생한다.")
    fun deletedFriendMemoUpdateTest() {
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = true
        )

        val exception = assertThrows<FriendTypeException> {
            friendCommandService.updateFriendMemo(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = FriendMemoUpdateCommand(
                    friendUserSeq = FRIEND_USER_SEQ,
                    memo = MEMO
                )
            )
        }

        assertEquals(FRIEND_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "탈퇴한 친구의 메모를 저장하면 FriendTypeException이 발생한다.")
    fun withdrawnFriendMemoUpdateTest() {
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )
        updateUserDeleted(userSeq = FRIEND_USER_SEQ)

        val exception = assertThrows<FriendTypeException> {
            friendCommandService.updateFriendMemo(
                tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                command = FriendMemoUpdateCommand(
                    friendUserSeq = FRIEND_USER_SEQ,
                    memo = MEMO
                )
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
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )
        val lock = redissonClient.getLock(FRIEND_LOCK_KEY)
        lock.lock()

        val results = try {
            CompletableFuture.supplyAsync {
                listOf(
                    runCatching {
                        friendFacade.updateFriendMemo(
                            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
                            command = FriendMemoUpdateCommand(
                                friendUserSeq = FRIEND_USER_SEQ,
                                memo = MEMO
                            )
                        )
                    },
                    runCatching {
                        friendFacade.deleteFriend(
                            tlUser = createThanksLetterUser(userSeq = FRIEND_USER_SEQ),
                            command = FriendDeleteCommand(
                                friendUserSeq = USER_SEQ,
                                deletedAt = DELETED_AT
                            )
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
        insertFriends(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            deleted = false
        )
        updateFriendMemo(
            source = USER_SEQ,
            target = FRIEND_USER_SEQ,
            memo = MEMO
        )
        updateFriendMemo(
            source = FRIEND_USER_SEQ,
            target = USER_SEQ,
            memo = MEMO
        )

        friendCommandService.deleteFriend(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            command = FriendDeleteCommand(
                friendUserSeq = FRIEND_USER_SEQ,
                deletedAt = DELETED_AT
            )
        )

        assertAll(
            { assertNull(findFriendMemo(source = USER_SEQ, target = FRIEND_USER_SEQ)) },
            { assertNull(findFriendMemo(source = FRIEND_USER_SEQ, target = USER_SEQ)) }
        )
    }
}
