package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity

interface RollingPaperQueryUseCase {
    fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity
}
