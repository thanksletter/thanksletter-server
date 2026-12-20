package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperHiddenJpaEntity

interface RollingPaperHiddenQueryRepository {
    fun findByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): RollingPaperHiddenJpaEntity?
}
