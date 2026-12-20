package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperPostItSummaryDto
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor

class RollingPaperPostItSummaryResponse(
    val postItId: String,
    val authorName: String,
    val colorCode: RollingPaperPostItColor
) {

    companion object {
        fun from(postItSummary: RollingPaperPostItSummaryDto): RollingPaperPostItSummaryResponse {
            return RollingPaperPostItSummaryResponse(
                postItId = postItSummary.postItId,
                authorName = postItSummary.authorName,
                colorCode = postItSummary.colorCode
            )
        }
    }
}
