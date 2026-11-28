package com.thanksletter.app.core.rollingpaper.application.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize

data class RollingPaperPostItCreateCommand(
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
        postItId: String,
        rollingPaperSeq: Long,
        authorUserSeq: Long,
        authorName: String
    ): RollingPaperPostItJpaEntity {
        return RollingPaperPostItJpaEntity(
            postItId = postItId,
            rollingPaperSeq = rollingPaperSeq,
            authorUserSeq = authorUserSeq,
            anonymousKeyHash = null,
            authorName = authorName,
            _content = content,
            _colorCode = colorCode,
            _displayStyle = displayStyle,
            _textSize = textSize,
            _positionX = positionX,
            _positionY = positionY,
            _width = width,
            _height = height,
            _rotation = rotation
        )
    }
}
