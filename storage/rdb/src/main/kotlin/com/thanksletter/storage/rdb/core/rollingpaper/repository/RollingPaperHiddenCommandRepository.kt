package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperHiddenJpaEntity

interface RollingPaperHiddenCommandRepository {
    fun save(rollingPaperHidden: RollingPaperHiddenJpaEntity): RollingPaperHiddenJpaEntity
}
