package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType

class RollingPaperDetailResponse(
    val rollingPaperId: String,
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val shareToken: String?,
    val postIts: List<RollingPaperPostItResponse>
) {

    companion object {
        fun from(rollingPaperDetail: RollingPaperDetailDto): RollingPaperDetailResponse {
            return RollingPaperDetailResponse(
                rollingPaperId = rollingPaperDetail.rollingPaperId,
                paperType = rollingPaperDetail.paperType,
                title = rollingPaperDetail.title,
                description = rollingPaperDetail.description,
                backgroundColor = rollingPaperDetail.backgroundColor,
                backgroundPattern = rollingPaperDetail.backgroundPattern,
                shareToken = rollingPaperDetail.shareToken,
                postIts = rollingPaperDetail.postIts.map { RollingPaperPostItResponse.from(postIt = it) }
            )
        }
    }
}
