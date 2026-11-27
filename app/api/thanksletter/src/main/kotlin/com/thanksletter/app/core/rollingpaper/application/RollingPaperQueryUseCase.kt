package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity

interface RollingPaperQueryUseCase {
    fun findRollingPaperDetailByRollingPaperIdAndUserSeq(
        rollingPaperId: String,
        userSeq: Long
    ): RollingPaperDetailDto

    fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity

    fun findRollingPaperEntityByRollingPaperIdForUpdate(rollingPaperId: String): RollingPaperJpaEntity
}
