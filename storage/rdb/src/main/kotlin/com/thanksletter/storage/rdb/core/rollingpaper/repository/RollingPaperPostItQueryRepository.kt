package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity

interface RollingPaperPostItQueryRepository {
    fun findByPostItId(postItId: String): RollingPaperPostItJpaEntity?

    fun findByPostItIdForUpdate(postItId: String): RollingPaperPostItJpaEntity?

    fun findVisibleByRollingPaperSeq(rollingPaperSeq: Long): List<RollingPaperPostItJpaEntity>

    fun existsActiveByRollingPaperSeqAndAuthorUserSeq(
        rollingPaperSeq: Long,
        authorUserSeq: Long
    ): Boolean
}
