package com.thanksletter.app.core.rollingpaper.application.dto

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType

data class RollingPaperSummaryDto(
    val rollingPaperSeq: Long,
    val rollingPaperId: String,
    val paperType: RollingPaperType,
    val title: String,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern
) {

    companion object {
        fun from(rollingPaper: RollingPaperJpaEntity): RollingPaperSummaryDto {
            return RollingPaperSummaryDto(
                rollingPaperSeq = rollingPaper.seq!!,
                rollingPaperId = rollingPaper.rollingPaperId,
                paperType = rollingPaper.paperType,
                title = rollingPaper.title,
                backgroundColor = rollingPaper.backgroundColor,
                backgroundPattern = rollingPaper.backgroundPattern
            )
        }
    }
}
