package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.modules.api.paging.Cursor
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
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
        private const val PAGE_LIMIT = 2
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
    @DisplayName(value = "친구 목록을 조회하면 최근에 친구가 된 순서로 닉네임을 응답한다.")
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
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertAll(
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ, FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq }) },
            { assertEquals(listOf("서준", "민서"), friendSummaries.map { it.nickname }) }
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
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "다음 페이지 정보를 전달하면 그보다 먼저 친구가 된 친구부터 조회 개수보다 한 명 더 조회한다.")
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
            cursor = Cursor(
                index = null,
                limit = 1
            )
        )

        val secondPage = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = Cursor(
                index = firstPage.first().friendSeq,
                limit = 1
            )
        )

        assertAll(
            { assertEquals(listOf(THIRD_FRIEND_USER_SEQ, SECOND_FRIEND_USER_SEQ), firstPage.map { it.userSeq }) },
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ, FIRST_FRIEND_USER_SEQ), secondPage.map { it.userSeq }) }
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
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertEquals(emptyList<Long>(), friendSummaries.map { it.userSeq })
    }
}
