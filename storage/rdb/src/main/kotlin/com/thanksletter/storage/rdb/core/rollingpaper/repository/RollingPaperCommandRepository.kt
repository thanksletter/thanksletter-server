package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity

interface RollingPaperCommandRepository {
    fun save(rollingPaper: RollingPaperJpaEntity): RollingPaperJpaEntity
}
