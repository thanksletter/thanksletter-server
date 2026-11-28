package com.thanksletter.app.core.rollingpaper.presentation.request

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItDisplayStyle
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItTextSize

data class RollingPaperPostItUpdateRequest(
    val content: String,
    val colorCode: RollingPaperPostItColor,
    val displayStyle: RollingPaperPostItDisplayStyle,
    val textSize: RollingPaperPostItTextSize,
    val width: Int,
    val height: Int
)
