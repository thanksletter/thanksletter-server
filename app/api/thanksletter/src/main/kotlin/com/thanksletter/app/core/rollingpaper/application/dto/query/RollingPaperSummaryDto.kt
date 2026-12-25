package com.thanksletter.app.core.rollingpaper.application.dto.query

import com.thanksletter.app.core.rollingpaper.persistence.dto.RollingPaperPostItSummaryDto
import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity

data class RollingPaperSummaryDto(
    val rollingPaperSeq: Long,
    val rollingPaperId: String,
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val owner: Boolean,
    val ownerNickname: String,
    val postIts: List<RollingPaperPostItSummaryDto>
) {

    companion object {
        fun of(
            rollingPaper: RollingPaperJpaEntity,
            postIts: List<RollingPaperPostItSummaryDto>,
            userSeq: Long,
            ownerNickname: String
        ): RollingPaperSummaryDto {
            return RollingPaperSummaryDto(
                rollingPaperSeq = rollingPaper.seq!!,
                rollingPaperId = rollingPaper.rollingPaperId,
                paperType = rollingPaper.paperType,
                title = rollingPaper.title,
                description = rollingPaper.description,
                backgroundColor = rollingPaper.backgroundColor,
                backgroundPattern = rollingPaper.backgroundPattern,
                owner = rollingPaper.isOwnedBy(userSeq = userSeq),
                ownerNickname = ownerNickname,
                postIts = postIts
            )
        }
    }
}
