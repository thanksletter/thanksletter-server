package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItReportJpaEntity

interface RollingPaperPostItReportCommandRepository {
    fun save(postItReport: RollingPaperPostItReportJpaEntity): RollingPaperPostItReportJpaEntity
}
