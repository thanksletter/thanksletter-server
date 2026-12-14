package com.thanksletter.app.core.rollingpaper.presentation.request

import com.thanksletter.domain.rollingpaper.RollingPaperType
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern

data class RollingPaperCreateRequest(
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val password: String?
)
