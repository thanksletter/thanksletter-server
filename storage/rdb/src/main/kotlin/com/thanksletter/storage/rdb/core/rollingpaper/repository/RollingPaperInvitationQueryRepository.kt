package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationJpaEntity

interface RollingPaperInvitationQueryRepository {
    fun findByRollingPaperSeqAndInviteeUserSeq(
        rollingPaperSeq: Long,
        inviteeUserSeq: Long
    ): RollingPaperInvitationJpaEntity?

    fun findActiveBySeq(seq: Long): RollingPaperInvitationJpaEntity?

    fun findActiveRollingPaperIdBySeq(seq: Long): String?
}
