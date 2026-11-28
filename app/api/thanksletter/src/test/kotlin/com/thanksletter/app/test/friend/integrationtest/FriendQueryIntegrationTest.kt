package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 친구 목록 조회 통합 테스트")
internal class FriendQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val USER_SEQ = 1L
        private const val FIRST_FRIEND_USER_SEQ = 2L
        private const val SECOND_FRIEND_USER_SEQ = 3L
        private const val THIRD_FRIEND_USER_SEQ = 4L
        private const val PAGE_SIZE = 2
    }

    @Autowired
    private lateinit var friendQueryService: FriendQueryUseCase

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
    @DisplayName(value = "친구 목록을 조회하면 최근에 친구가 된 순서로 닉네임과 친구가 된 시각을 응답한다.")
    fun friendSummariesTest() {
        insertFriends(
            userSeq = USER_SEQ,
            otherUserSeq = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        insertFriends(
            userSeq = USER_SEQ,
            otherUserSeq = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )

        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = null,
            size = PAGE_SIZE
        )

        assertAll(
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ, FIRST_FRIEND_USER_SEQ), friendSummaries.friends.map { it.friendUserSeq }) },
            { assertEquals(listOf("서준", "민서"), friendSummaries.friends.map { it.nickname }) },
            { assertNotNull(friendSummaries.friends.first().friendedAt) },
            { assertNull(friendSummaries.nextCursor) }
        )
    }

    @Test
    @DisplayName(value = "삭제한 친구와 탈퇴한 친구는 목록에 포함되지 않는다.")
    fun deletedAndWithdrawnFriendExclusionTest() {
        insertFriends(
            userSeq = USER_SEQ,
            otherUserSeq = FIRST_FRIEND_USER_SEQ,
            deleted = true
        )
        insertFriends(
            userSeq = USER_SEQ,
            otherUserSeq = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )
        insertFriends(
            userSeq = USER_SEQ,
            otherUserSeq = THIRD_FRIEND_USER_SEQ,
            deleted = false
        )
        updateUserDeleted(userSeq = THIRD_FRIEND_USER_SEQ)

        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = null,
            size = PAGE_SIZE
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ), friendSummaries.friends.map { it.friendUserSeq })
    }

    @Test
    @DisplayName(value = "친구가 한 페이지보다 많으면 다음 페이지 커서로 나머지 친구를 조회한다.")
    fun friendSummariesCursorTest() {
        listOf(FIRST_FRIEND_USER_SEQ, SECOND_FRIEND_USER_SEQ, THIRD_FRIEND_USER_SEQ).forEach {
            insertFriends(
                userSeq = USER_SEQ,
                otherUserSeq = it,
                deleted = false
            )
        }
        val firstPage = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = null,
            size = PAGE_SIZE
        )

        val secondPage = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = firstPage.nextCursor,
            size = PAGE_SIZE
        )

        assertAll(
            { assertEquals(listOf(THIRD_FRIEND_USER_SEQ, SECOND_FRIEND_USER_SEQ), firstPage.friends.map { it.friendUserSeq }) },
            { assertNotNull(firstPage.nextCursor) },
            { assertEquals(listOf(FIRST_FRIEND_USER_SEQ), secondPage.friends.map { it.friendUserSeq }) },
            { assertNull(secondPage.nextCursor) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 친구는 내 목록에 포함되지 않는다.")
    fun otherUserFriendExclusionTest() {
        insertFriends(
            userSeq = FIRST_FRIEND_USER_SEQ,
            otherUserSeq = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )

        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = null,
            size = PAGE_SIZE
        )

        assertEquals(emptyList<Long>(), friendSummaries.friends.map { it.friendUserSeq })
    }
}
