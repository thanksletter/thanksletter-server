package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity

interface RollingPaperPostItCommandRepository {
    fun save(postIt: RollingPaperPostItJpaEntity): RollingPaperPostItJpaEntity
}
