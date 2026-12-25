package com.thanksletter.app.test.user.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.core.user.application.UserBlockCommandUseCase
import com.thanksletter.app.core.user.application.UserBlockQueryUseCase
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.dto.command.UserBlockCreateCommand
import com.thanksletter.modules.api.paging.Cursor
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] 사용자 차단 목록 조회 통합 테스트")
internal class UserBlockQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val BLOCKER_USER_SEQ = 1L
        private const val FIRST_BLOCKED_USER_SEQ = 2L
        private const val SECOND_BLOCKED_USER_SEQ = 3L
        private const val THIRD_BLOCKED_USER_SEQ = 4L
        private const val PAGE_LIMIT = 2
    }

    @Autowired
    private lateinit var userBlockQueryService: UserBlockQueryUseCase

    @Autowired
    private lateinit var userBlockCommandService: UserBlockCommandUseCase

    @Autowired
    private lateinit var userCommandService: UserCommandUseCase

    @BeforeEach
    fun setUp() {
        listOf(
            BLOCKER_USER_SEQ to "지민",
            FIRST_BLOCKED_USER_SEQ to "민서",
            SECOND_BLOCKED_USER_SEQ to "서준",
            THIRD_BLOCKED_USER_SEQ to "하윤"
        ).forEach { (userSeq, nickname) ->
            insertUserSocialAccount(
                userSeq = userSeq,
                nickname = nickname
            )
        }
    }

    @Test
    @DisplayName(value = "차단 목록을 조회하면 최근에 차단한 순서로 닉네임을 응답한다.")
    fun userBlockSummariesTest() {
        listOf(FIRST_BLOCKED_USER_SEQ, SECOND_BLOCKED_USER_SEQ).forEach {
            val command = UserBlockCreateCommand(blockedUserSeq = it)
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = command
            )
        }

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val userBlocks = userBlockQueryService.findUserBlockSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(SECOND_BLOCKED_USER_SEQ, FIRST_BLOCKED_USER_SEQ), userBlocks.map { it.userSeq }) },
            { assertEquals(listOf("서준", "민서"), userBlocks.map { it.nickname }) }
        )
    }

    @Test
    @DisplayName(value = "차단을 해제한 사용자와 탈퇴한 사용자는 목록에 포함되지 않는다.")
    fun unblockedAndWithdrawnUserExclusionTest() {
        val firstUserBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = FIRST_BLOCKED_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            command = firstUserBlockCreateCommand
        )
        userBlockCommandService.unblockUserByBlockedUserSeq(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            blockedUserSeq = FIRST_BLOCKED_USER_SEQ
        )
        listOf(SECOND_BLOCKED_USER_SEQ, THIRD_BLOCKED_USER_SEQ).forEach {
            val secondUserBlockCreateCommand = UserBlockCreateCommand(blockedUserSeq = it)
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = secondUserBlockCreateCommand
            )
        }
        userCommandService.withdrawUser(tlUser = createThanksLetterUser(userSeq = THIRD_BLOCKED_USER_SEQ))

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val userBlocks = userBlockQueryService.findUserBlockSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(listOf(SECOND_BLOCKED_USER_SEQ), userBlocks.map { it.userSeq })
    }

    @Test
    @DisplayName(value = "다음 페이지 정보를 전달하면 그보다 먼저 차단한 사용자를 조회 개수만큼 조회한다.")
    fun userBlockSummariesFetchLimitTest() {
        listOf(FIRST_BLOCKED_USER_SEQ, SECOND_BLOCKED_USER_SEQ, THIRD_BLOCKED_USER_SEQ).forEach {
            val command = UserBlockCreateCommand(blockedUserSeq = it)
            userBlockCommandService.blockUser(
                tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
                command = command
            )
        }
        val firstCursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val firstPage = userBlockQueryService.findUserBlockSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            cursor = firstCursor
        )

        val cursor = Cursor(
            index = firstPage.last().userBlockSeq,
            limit = PAGE_LIMIT
        )
        val secondPage = userBlockQueryService.findUserBlockSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            cursor = cursor
        )

        assertAll(
            { assertEquals(listOf(THIRD_BLOCKED_USER_SEQ, SECOND_BLOCKED_USER_SEQ), firstPage.map { it.userSeq }) },
            { assertEquals(listOf(FIRST_BLOCKED_USER_SEQ), secondPage.map { it.userSeq }) }
        )
    }

    @Test
    @DisplayName(value = "다른 사용자가 나를 차단한 정보는 내 목록에 포함되지 않는다.")
    fun blockedByOtherUserExclusionTest() {
        val command = UserBlockCreateCommand(blockedUserSeq = BLOCKER_USER_SEQ)
        userBlockCommandService.blockUser(
            tlUser = createThanksLetterUser(userSeq = FIRST_BLOCKED_USER_SEQ),
            command = command
        )

        val cursor = Cursor(
            index = null,
            limit = PAGE_LIMIT
        )
        val userBlocks = userBlockQueryService.findUserBlockSummariesByCursor(
            tlUser = createThanksLetterUser(userSeq = BLOCKER_USER_SEQ),
            cursor = cursor
        )

        assertEquals(emptyList<Long>(), userBlocks.map { it.userSeq })
    }
}
