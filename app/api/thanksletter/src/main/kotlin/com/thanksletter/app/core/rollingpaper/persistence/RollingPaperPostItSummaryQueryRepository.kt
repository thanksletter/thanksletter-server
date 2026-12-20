package com.thanksletter.app.core.rollingpaper.persistence

import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperPostItSummaryDto

interface RollingPaperPostItSummaryQueryRepository {
    fun findVisibleByRollingPaperSeqs(rollingPaperSeqs: Collection<Long>): List<RollingPaperPostItSummaryDto>
}
