package com.thanksletter.app.core.rollingpaper.application.dto

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType

data class RollingPaperDetailDto(
    val rollingPaperId: String,
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val shareToken: String?,
    val postIts: List<RollingPaperPostItDto>
) {

    companion object {
        fun of(
            rollingPaper: RollingPaperJpaEntity,
            postIts: List<RollingPaperPostItJpaEntity>,
            userSeq: Long
        ): RollingPaperDetailDto {
            val shareToken = if (rollingPaper.isOwnedBy(userSeq = userSeq)) rollingPaper.shareToken else null
            return RollingPaperDetailDto(
                rollingPaperId = rollingPaper.rollingPaperId,
                paperType = rollingPaper.paperType,
                title = rollingPaper.title,
                description = rollingPaper.description,
                backgroundColor = rollingPaper.backgroundColor,
                backgroundPattern = rollingPaper.backgroundPattern,
                shareToken = shareToken,
                postIts = postIts.map { RollingPaperPostItDto.from(postIt = it) }
            )
        }
    }
}
