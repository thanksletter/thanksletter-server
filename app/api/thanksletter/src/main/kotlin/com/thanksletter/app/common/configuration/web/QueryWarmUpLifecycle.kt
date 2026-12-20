package com.thanksletter.app.common.configuration.web

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.log
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.context.SmartLifecycle
import org.springframework.stereotype.Component

@Component
class QueryWarmUpLifecycle(
    private val userQueryService: UserQueryUseCase,
    private val friendQueryService: FriendQueryUseCase,
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val noteQueryService: NoteQueryUseCase,
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperInvitationQueryService: RollingPaperInvitationQueryUseCase
) : SmartLifecycle {

    companion object {
        private const val ABSENT_USER_SEQ = 0L
        private const val ABSENT_SESSION_ID = ""
        private const val PAGE_SIZE = 20
        private const val PHASE_BEFORE_WEB_SERVER = 0
    }

    @Volatile
    private var running = false

    override fun start() {
        try {
            executeQueries()
        } catch (exception: Exception) {
            log.warn("서버 시작 전 조회 사전 실행에 실패했습니다.", exception)
        }
        running = true
    }

    override fun stop() {
        running = false
    }

    override fun isRunning(): Boolean {
        return running
    }

    override fun getPhase(): Int {
        return PHASE_BEFORE_WEB_SERVER
    }

    private fun executeQueries() {
        val tlUser = ThanksLetterUser.of(
            userSeq = ABSENT_USER_SEQ,
            sessionId = ABSENT_SESSION_ID
        )
        val cursor = Cursor(
            index = null,
            limit = PAGE_SIZE
        )
        userQueryService.findNicknameByUserSeq(userSeq = ABSENT_USER_SEQ)
        userQueryService.existsAllCurrentTermsAgreementByUserSeq(userSeq = ABSENT_USER_SEQ)
        friendQueryService.findFriendSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        friendRequestQueryService.findSentFriendRequestSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        noteQueryService.findSentNoteSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor,
            now = Instant.now()
        )
        rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
        rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
            tlUser = tlUser,
            cursor = cursor
        )
    }
}
