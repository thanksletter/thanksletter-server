package com.thanksletter.app.core.rollingpaper.application.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize

data class RollingPaperPostItCreateCommand(
    val userSeq: Long,
    val rollingPaperId: String,
    val anonymous: Boolean,
    val authorName: String?,
    val content: String,
    val colorCode: RollingPaperPostItColor,
    val displayStyle: RollingPaperPostItDisplayStyle,
    val textSize: RollingPaperPostItTextSize,
    val positionX: Int,
    val positionY: Int,
    val width: Int,
    val height: Int,
    val rotation: Short
) {

    fun toEntity(
        id: String,
        rollingPaperSeq: Long,
        authorName: String
    ): RollingPaperPostItJpaEntity {
        return RollingPaperPostItJpaEntity(
            id = id,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = userSeq,
            anonymousKeyHash = null,
            authorName = authorName,
            content = content,
            colorCode = colorCode,
            displayStyle = displayStyle,
            textSize = textSize,
            positionX = positionX,
            positionY = positionY,
            width = width,
            height = height,
            rotation = rotation
        )
    }
}
