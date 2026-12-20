package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperSummaryDto
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern

class RollingPaperSummaryResponse(
    val rollingPaperSeq: Long,
    val rollingPaperId: String,
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val owner: Boolean,
    val ownerNickname: String,
    val postIts: List<RollingPaperPostItSummaryResponse>
) {

    companion object {
        fun from(rollingPaperSummary: RollingPaperSummaryDto): RollingPaperSummaryResponse {
            return RollingPaperSummaryResponse(
                rollingPaperSeq = rollingPaperSummary.rollingPaperSeq,
                rollingPaperId = rollingPaperSummary.rollingPaperId,
                paperType = rollingPaperSummary.paperType,
                title = rollingPaperSummary.title,
                description = rollingPaperSummary.description,
                backgroundColor = rollingPaperSummary.backgroundColor,
                backgroundPattern = rollingPaperSummary.backgroundPattern,
                owner = rollingPaperSummary.owner,
                ownerNickname = rollingPaperSummary.ownerNickname,
                postIts = rollingPaperSummary.postIts.map { RollingPaperPostItSummaryResponse.from(postItSummary = it) }
            )
        }
    }
}
