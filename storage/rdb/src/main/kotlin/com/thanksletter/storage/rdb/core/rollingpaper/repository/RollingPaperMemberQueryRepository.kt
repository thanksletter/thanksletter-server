package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity

interface RollingPaperMemberQueryRepository {
    fun existsActiveByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): Boolean

    fun findActiveByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): RollingPaperMemberJpaEntity?

    fun countActiveByRollingPaperSeq(rollingPaperSeq: Long): Long

    fun findActiveByRollingPaperSeq(rollingPaperSeq: Long): List<RollingPaperMemberJpaEntity>

    fun findByRollingPaperSeqAndUserSeq(
        rollingPaperSeq: Long,
        userSeq: Long
    ): RollingPaperMemberJpaEntity?
}
