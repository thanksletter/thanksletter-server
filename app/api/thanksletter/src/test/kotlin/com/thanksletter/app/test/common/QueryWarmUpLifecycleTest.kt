package com.thanksletter.app.test.common

import com.thanksletter.app.common.configuration.web.QueryWarmUpLifecycle
import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Duration
import java.util.concurrent.CountDownLatch
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.context.SmartLifecycle

@DisplayName(value = "[UnitTest] 서버 시작 전 조회 사전 실행 테스트")
internal class QueryWarmUpLifecycleTest {

    companion object {
        private const val ROUND_COUNT = 2
        private const val WEB_SERVER_PHASE = SmartLifecycle.DEFAULT_PHASE - 2048
        private val WARM_UP_TIMEOUT: Duration = Duration.ofSeconds(30)
        private val SHORT_WARM_UP_TIMEOUT: Duration = Duration.ofMillis(200)
        private val START_LIMIT: Duration = Duration.ofSeconds(5)
    }

    private val userQueryService = mockk<UserQueryUseCase>(relaxed = true)
    private val friendQueryService = mockk<FriendQueryUseCase>(relaxed = true)
    private val friendRequestQueryService = mockk<FriendRequestQueryUseCase>(relaxed = true)
    private val noteQueryService = mockk<NoteQueryUseCase>(relaxed = true)
    private val rollingPaperQueryService = mockk<RollingPaperQueryUseCase>(relaxed = true)
    private val rollingPaperInvitationQueryService = mockk<RollingPaperInvitationQueryUseCase>(relaxed = true)

    private val queryWarmUpLifecycle = createQueryWarmUpLifecycle(warmUpTimeout = WARM_UP_TIMEOUT)

    @Test
    @DisplayName(value = "요청을 수신하기 전에 친구, 쪽지, 롤링 페이퍼 목록 조회를 실행한다.")
    fun queryWarmUpTest() {
        queryWarmUpLifecycle.start()

        verify(exactly = ROUND_COUNT) {
            friendQueryService.findFriendSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
            noteQueryService.findReceivedNoteSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
            rollingPaperQueryService.findRollingPaperSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        }
        assertAll(
            { assertTrue(queryWarmUpLifecycle.isRunning) },
            { assertTrue(queryWarmUpLifecycle.phase < WEB_SERVER_PHASE) }
        )
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 목록 조회에 실패해도 롤링 페이퍼 초대 조회를 실행하고 다음 회차에 다시 조회한다.")
    fun queryWarmUpPartialFailureTest() {
        every {
            rollingPaperQueryService.findRollingPaperSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        } throws IllegalStateException() andThen emptyList()

        queryWarmUpLifecycle.start()

        verify(exactly = ROUND_COUNT) {
            rollingPaperQueryService.findRollingPaperSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
            rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
                tlUser = any(),
                cursor = any()
            )
        }
    }

    @Test
    @DisplayName(value = "조회 사전 실행에 실패해도 서버 시작을 계속한다.")
    fun queryWarmUpFailureTest() {
        every { userQueryService.findNicknameByUserSeq(userSeq = any()) } throws IllegalStateException()

        queryWarmUpLifecycle.start()

        assertTrue(queryWarmUpLifecycle.isRunning)
    }

    @Test
    @DisplayName(value = "조회가 응답하지 않으면 제한 시간까지만 대기하고 서버 시작을 계속한다.")
    fun queryWarmUpTimeoutTest() {
        val latch = CountDownLatch(1)
        val queryWarmUpLifecycle = createQueryWarmUpLifecycle(warmUpTimeout = SHORT_WARM_UP_TIMEOUT)
        every { userQueryService.findNicknameByUserSeq(userSeq = any()) } answers {
            latch.await()
            null
        }

        assertTimeoutPreemptively(START_LIMIT) { queryWarmUpLifecycle.start() }

        latch.countDown()
        assertTrue(queryWarmUpLifecycle.isRunning)
    }

    private fun createQueryWarmUpLifecycle(warmUpTimeout: Duration): QueryWarmUpLifecycle {
        return QueryWarmUpLifecycle(
            userQueryService = userQueryService,
            friendQueryService = friendQueryService,
            friendRequestQueryService = friendRequestQueryService,
            noteQueryService = noteQueryService,
            rollingPaperQueryService = rollingPaperQueryService,
            rollingPaperInvitationQueryService = rollingPaperInvitationQueryService,
            warmUpTimeout = warmUpTimeout
        )
    }
}
