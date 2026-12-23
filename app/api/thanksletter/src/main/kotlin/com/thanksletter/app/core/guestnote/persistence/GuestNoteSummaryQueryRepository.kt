package com.thanksletter.app.core.guestnote.persistence

import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteSentSummaryDto
import java.time.LocalDateTime

interface GuestNoteSummaryQueryRepository {
    fun findSentBySenderUserSeqAndCursor(
        senderUserSeq: Long,
        index: Long?,
        size: Int,
        now: LocalDateTime
    ): List<GuestNoteSentSummaryDto>
}
