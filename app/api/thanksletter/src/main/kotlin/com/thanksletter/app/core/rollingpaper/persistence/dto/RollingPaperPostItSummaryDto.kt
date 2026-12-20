package com.thanksletter.app.core.rollingpaper.persistence.dto

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity.Companion.ANONYMOUS_AUTHOR_NAME

data class RollingPaperPostItSummaryDto(
    val rollingPaperSeq: Long,
    val postItId: String,
    val authorUserSeq: Long?,
    val authorName: String,
    val colorCode: RollingPaperPostItColor
) {

    fun isAnonymous(): Boolean {
        return authorName == ANONYMOUS_AUTHOR_NAME
    }
}
