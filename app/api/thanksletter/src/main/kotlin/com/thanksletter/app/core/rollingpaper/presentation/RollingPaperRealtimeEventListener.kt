package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDeletedDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperMemberLeftDto
import com.thanksletter.app.core.user.application.dto.LoginSessionDeletedDto
import com.thanksletter.app.core.user.application.dto.UserLoginSessionsDeletedDto
import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener

@Component
class RollingPaperRealtimeEventListener(
    private val rollingPaperRealtimeHandler: RollingPaperRealtimeHandler
) {

    @TransactionalEventListener
    fun closeLeftMemberSessions(memberLeft: RollingPaperMemberLeftDto) {
        rollingPaperRealtimeHandler.closeUserSessions(
            rollingPaperId = memberLeft.rollingPaperId,
            userSeq = memberLeft.userSeq
        )
    }

    @TransactionalEventListener
    fun closeDeletedRollingPaperSessions(rollingPaperDeleted: RollingPaperDeletedDto) {
        rollingPaperRealtimeHandler.closeRollingPaperSessions(rollingPaperId = rollingPaperDeleted.rollingPaperId)
    }

    @EventListener
    fun closeLoggedOutSessions(loginSessionDeleted: LoginSessionDeletedDto) {
        rollingPaperRealtimeHandler.closeLoginSessionSessions(
            userSeq = loginSessionDeleted.userSeq,
            loginSessionId = loginSessionDeleted.sessionId
        )
    }

    @EventListener
    fun closeUserSessions(userLoginSessionsDeleted: UserLoginSessionsDeletedDto) {
        rollingPaperRealtimeHandler.closeAllUserSessions(userSeq = userLoginSessionsDeleted.userSeq)
    }
}
