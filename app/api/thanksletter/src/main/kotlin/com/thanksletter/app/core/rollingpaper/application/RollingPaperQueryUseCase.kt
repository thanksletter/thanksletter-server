package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto

interface RollingPaperQueryUseCase {
    fun findRollingPaperDetailByRollingPaperIdAndUserSeq(
        rollingPaperId: String,
        userSeq: Long
    ): RollingPaperDetailDto
}
