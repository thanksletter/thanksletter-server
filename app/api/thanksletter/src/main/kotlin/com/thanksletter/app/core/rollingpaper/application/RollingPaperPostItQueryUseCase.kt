package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.domain.rollingpaper.RollingPaper
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity

interface RollingPaperPostItQueryUseCase {
    fun findPostItEntityByPostItId(postItId: String): RollingPaperPostItJpaEntity

    fun findPostItEntityByPostItIdForUpdate(postItId: String): RollingPaperPostItJpaEntity

    fun findRollingPaperBySeq(rollingPaperSeq: Long): RollingPaper
}
