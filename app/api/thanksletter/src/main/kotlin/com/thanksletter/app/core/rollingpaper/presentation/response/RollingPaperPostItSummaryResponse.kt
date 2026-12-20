package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperPostItSummaryDto
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor

class RollingPaperPostItSummaryResponse(
    val postItId: String,
    val authorName: String,
    val mine: Boolean,
    val colorCode: RollingPaperPostItColor
) {

    companion object {
        fun of(
            postItSummary: RollingPaperPostItSummaryDto,
            userSeq: Long
        ): RollingPaperPostItSummaryResponse {
            return RollingPaperPostItSummaryResponse(
                postItId = postItSummary.postItId,
                authorName = postItSummary.authorName,
                mine = postItSummary.authorUserSeq == userSeq,
                colorCode = postItSummary.colorCode
            )
        }
    }
}
