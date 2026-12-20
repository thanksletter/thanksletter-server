package com.thanksletter.app.core.rollingpaper.persistence.dto

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor

data class RollingPaperPostItSummaryDto(
    val rollingPaperSeq: Long,
    val postItId: String,
    val authorUserSeq: Long?,
    val authorName: String,
    val colorCode: RollingPaperPostItColor
)
