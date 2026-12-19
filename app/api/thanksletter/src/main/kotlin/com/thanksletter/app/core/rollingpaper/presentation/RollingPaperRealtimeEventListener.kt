package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDeletedDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperMemberLeftDto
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
}
