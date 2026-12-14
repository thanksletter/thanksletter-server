package com.thanksletter.app.core.note.persistence

import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
import java.time.LocalDateTime

interface NoteDraftDetailQueryRepository {
    fun findByUserSeqAndSavedAfter(
        userSeq: Long,
        savedAfter: LocalDateTime
    ): NoteDraftDto?
}
