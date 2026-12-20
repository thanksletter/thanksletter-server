package com.thanksletter.app.core.note.persistence

import com.thanksletter.app.core.note.persistence.dto.NoteDraftSummaryDto
import java.time.LocalDateTime

interface NoteDraftSummaryQueryRepository {
    fun findByUserSeqAndSavedAfter(
        userSeq: Long,
        savedAfter: LocalDateTime
    ): List<NoteDraftSummaryDto>
}
