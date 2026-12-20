package com.thanksletter.app.test.friend.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_USER_NOT_FOUND
import com.thanksletter.app.core.friend.exception.FriendTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.modules.api.paging.Cursor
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
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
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
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = true
        )
        insertFriends(
            source = USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = USER_SEQ,
            target = THIRD_FRIEND_USER_SEQ,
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
    @DisplayName(value = "다음 페이지 정보를 전달하면 그보다 먼저 친구가 된 친구를 조회 개수만큼 조회한다.")
    fun friendSummariesCursorTest() {
        listOf(FIRST_FRIEND_USER_SEQ, SECOND_FRIEND_USER_SEQ, THIRD_FRIEND_USER_SEQ).forEach {
            insertFriends(
                source = USER_SEQ,
                target = it,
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
            { assertEquals(listOf(THIRD_FRIEND_USER_SEQ), firstPage.map { it.userSeq }) },
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ), secondPage.map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 친구는 내 목록에 포함되지 않는다.")
    fun otherUserFriendExclusionTest() {
        insertFriends(
            source = FIRST_FRIEND_USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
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

    @Test
    @DisplayName(value = "친구 목록을 공개한 사용자의 친구 목록을 조회할 수 있다.")
    fun publicFriendSummariesTest() {
        insertFriends(
            source = FIRST_FRIEND_USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )

        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "친구 목록을 공개하지 않은 사용자의 친구 목록을 조회하면 CommonException이 발생한다.")
    fun privateFriendSummariesTest() {
        insertFriends(
            source = FIRST_FRIEND_USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )
        updateUserFriendListPrivate(userSeq = FIRST_FRIEND_USER_SEQ)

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
        insertFriends(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        updateUserFriendListPrivate(userSeq = USER_SEQ)

        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = USER_SEQ,
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertEquals(listOf(FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "탈퇴한 사용자의 친구 목록을 조회하면 FriendTypeException이 발생한다.")
    fun withdrawnUserFriendSummariesTest() {
        updateUserDeleted(userSeq = FIRST_FRIEND_USER_SEQ)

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
        insertFriends(
            source = FIRST_FRIEND_USER_SEQ,
            target = USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = FIRST_FRIEND_USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )
        insertUserBlock(
            blockerUserSeq = FIRST_FRIEND_USER_SEQ,
            blockedUserSeq = USER_SEQ
        )

        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertEquals(listOf(SECOND_FRIEND_USER_SEQ, USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "내가 차단한 사용자의 친구 목록을 조회하면 FriendTypeException이 발생한다.")
    fun blockedUserFriendSummariesTest() {
        insertUserBlock(
            blockerUserSeq = USER_SEQ,
            blockedUserSeq = FIRST_FRIEND_USER_SEQ
        )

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
    @DisplayName(value = "내가 차단한 친구는 내 친구 목록에 포함되지 않는다.")
    fun blockedFriendExclusionTest() {
        insertFriends(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )
        insertUserBlock(
            blockerUserSeq = USER_SEQ,
            blockedUserSeq = FIRST_FRIEND_USER_SEQ
        )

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
    @DisplayName(value = "차단을 해제한 친구는 내 친구 목록에 다시 포함된다.")
    fun unblockedFriendInclusionTest() {
        insertFriends(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        insertUserBlock(
            blockerUserSeq = USER_SEQ,
            blockedUserSeq = FIRST_FRIEND_USER_SEQ
        )
        updateUserBlockDeleted()

        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertEquals(listOf(FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "나를 차단한 친구의 내 친구 목록에서는 그 친구가 그대로 포함된다.")
    fun blockerFriendInclusionTest() {
        insertFriends(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        insertUserBlock(
            blockerUserSeq = FIRST_FRIEND_USER_SEQ,
            blockedUserSeq = USER_SEQ
        )

        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertEquals(listOf(FIRST_FRIEND_USER_SEQ), friendSummaries.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "내 친구 목록은 친구의 상태 메시지와 내가 작성한 메모를 응답하고 상대가 작성한 메모는 응답하지 않는다.")
    fun friendStatusMessageAndMemoTest() {
        insertFriends(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )
        updateUserStatusMessage(
            userSeq = FIRST_FRIEND_USER_SEQ,
            statusMessage = STATUS_MESSAGE
        )
        updateFriendMemo(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            memo = MEMO
        )
        updateFriendMemo(
            source = SECOND_FRIEND_USER_SEQ,
            target = USER_SEQ,
            memo = RECEIVED_MEMO
        )

        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertAll(
            { assertEquals(listOf(null, STATUS_MESSAGE), friendSummaries.map { it.statusMessage }) },
            { assertEquals(listOf(null, MEMO), friendSummaries.map { it.memo }) }
        )
    }

    @Test
    @DisplayName(value = "내 식별자로 내 친구 목록을 조회해도 상태 메시지와 메모를 응답한다.")
    fun myFriendStatusMessageAndMemoByUserSeqTest() {
        insertFriends(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            deleted = false
        )
        updateUserStatusMessage(
            userSeq = FIRST_FRIEND_USER_SEQ,
            statusMessage = STATUS_MESSAGE
        )
        updateFriendMemo(
            source = USER_SEQ,
            target = FIRST_FRIEND_USER_SEQ,
            memo = MEMO
        )

        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = USER_SEQ,
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertAll(
            { assertEquals(listOf(STATUS_MESSAGE), friendSummaries.map { it.statusMessage }) },
            { assertEquals(listOf(MEMO), friendSummaries.map { it.memo }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자의 친구 목록은 그 사용자가 작성한 메모와 친구의 상태 메시지를 응답하지 않는다.")
    fun otherUserFriendMemoExclusionTest() {
        insertFriends(
            source = FIRST_FRIEND_USER_SEQ,
            target = USER_SEQ,
            deleted = false
        )
        insertFriends(
            source = FIRST_FRIEND_USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            deleted = false
        )
        updateUserStatusMessage(
            userSeq = SECOND_FRIEND_USER_SEQ,
            statusMessage = STATUS_MESSAGE
        )
        updateFriendMemo(
            source = FIRST_FRIEND_USER_SEQ,
            target = USER_SEQ,
            memo = MEMO
        )
        updateFriendMemo(
            source = FIRST_FRIEND_USER_SEQ,
            target = SECOND_FRIEND_USER_SEQ,
            memo = MEMO
        )

        val friendSummaries = friendQueryService.findFriendSummariesByUserSeqAndCursor(
            tlUser = createThanksLetterUser(userSeq = USER_SEQ),
            userSeq = FIRST_FRIEND_USER_SEQ,
            cursor = Cursor(
                index = null,
                limit = PAGE_LIMIT
            )
        )

        assertAll(
            { assertEquals(listOf(SECOND_FRIEND_USER_SEQ, USER_SEQ), friendSummaries.map { it.userSeq }) },
            { assertEquals(listOf(null, null), friendSummaries.map { it.memo }) },
            { assertEquals(listOf(null, null), friendSummaries.map { it.statusMessage }) }
        )
    }
}
