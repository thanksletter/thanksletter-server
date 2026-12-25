package com.thanksletter.app.core.rollingpaper.application.dto.query

import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity

data class RollingPaperDetailDto(
    val rollingPaperId: String,
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val shareToken: String?,
    val owner: Boolean,
    val ownerNickname: String,
    val postIts: List<RollingPaperPostItDto>
) {

    companion object {
        fun of(
            rollingPaper: RollingPaperJpaEntity,
            postIts: List<RollingPaperPostItJpaEntity>,
            userSeq: Long,
            ownerNickname: String
        ): RollingPaperDetailDto {
            val owner = rollingPaper.isOwnedBy(userSeq = userSeq)
            val shareToken = if (owner || rollingPaper.isGroup()) rollingPaper.shareToken else null
            return RollingPaperDetailDto(
                rollingPaperId = rollingPaper.rollingPaperId,
                paperType = rollingPaper.paperType,
                title = rollingPaper.title,
                description = rollingPaper.description,
                backgroundColor = rollingPaper.backgroundColor,
                backgroundPattern = rollingPaper.backgroundPattern,
                shareToken = shareToken,
                owner = owner,
                ownerNickname = ownerNickname,
                postIts = postIts.map {
                    RollingPaperPostItDto.of(
                        postIt = it,
                        userSeq = userSeq
                    )
                }
            )
        }
    }
}
