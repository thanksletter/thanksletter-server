package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperPostItDto
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize

class RollingPaperPostItResponse(
    val postItId: String,
    val authorName: String,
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

    companion object {
        fun from(postIt: RollingPaperPostItDto): RollingPaperPostItResponse {
            return RollingPaperPostItResponse(
                postItId = postIt.postItId,
                authorName = postIt.authorName,
                content = postIt.content,
                colorCode = postIt.colorCode,
                displayStyle = postIt.displayStyle,
                textSize = postIt.textSize,
                positionX = postIt.positionX,
                positionY = postIt.positionY,
                width = postIt.width,
                height = postIt.height,
                rotation = postIt.rotation
            )
        }
    }
}
