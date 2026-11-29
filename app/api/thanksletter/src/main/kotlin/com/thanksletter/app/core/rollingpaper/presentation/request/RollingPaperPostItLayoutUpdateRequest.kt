package com.thanksletter.app.core.rollingpaper.presentation.request

data class RollingPaperPostItLayoutUpdateRequest(
    val positionX: Int?,
    val positionY: Int?,
    val rotation: Short?
)
