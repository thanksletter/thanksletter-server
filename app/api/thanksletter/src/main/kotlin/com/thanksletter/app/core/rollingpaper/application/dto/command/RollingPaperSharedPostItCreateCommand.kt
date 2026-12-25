package com.thanksletter.app.core.rollingpaper.application.dto.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize

data class RollingPaperSharedPostItCreateCommand(
    val shareToken: String,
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

    fun toPostItCreateCommand(rollingPaperId: String): RollingPaperPostItCreateCommand {
        return RollingPaperPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = anonymous,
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
