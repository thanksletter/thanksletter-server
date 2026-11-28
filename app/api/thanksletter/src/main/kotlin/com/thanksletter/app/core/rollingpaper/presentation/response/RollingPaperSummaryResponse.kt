package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperSummaryDto
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType

class RollingPaperSummaryResponse(
    val rollingPaperSeq: Long,
    val rollingPaperId: String,
    val paperType: RollingPaperType,
    val title: String,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern
) {

    companion object {
        fun from(rollingPaperSummary: RollingPaperSummaryDto): RollingPaperSummaryResponse {
            return RollingPaperSummaryResponse(
                rollingPaperSeq = rollingPaperSummary.rollingPaperSeq,
                rollingPaperId = rollingPaperSummary.rollingPaperId,
                paperType = rollingPaperSummary.paperType,
                title = rollingPaperSummary.title,
                backgroundColor = rollingPaperSummary.backgroundColor,
                backgroundPattern = rollingPaperSummary.backgroundPattern
            )
        }
    }
}
