package com.thanksletter.app.core.user.persistence

import com.thanksletter.app.core.user.persistence.dto.UserBlockSummaryDto

interface UserBlockSummaryQueryRepository {
    fun findActiveByBlockerUserSeqAndCursor(
        blockerUserSeq: Long,
        index: Long?,
        size: Int
    ): List<UserBlockSummaryDto>
}
