package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity

interface RollingPaperQueryRepository {
    fun findActiveByRollingPaperSeq(rollingPaperSeq: Long): RollingPaperJpaEntity?

    fun findActiveByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity?

    fun findActiveByShareToken(shareToken: String): RollingPaperJpaEntity?

    fun findActiveByShareTokenForShare(shareToken: String): RollingPaperJpaEntity?

    fun findByRollingPaperIdForUpdate(rollingPaperId: String): RollingPaperJpaEntity?

    fun findActivePersonalByUserSeq(userSeq: Long): RollingPaperJpaEntity?

    fun findActiveParticipatedByUserSeqAndCursor(
        userSeq: Long,
        index: Long?,
        size: Int
    ): List<RollingPaperJpaEntity>
}
