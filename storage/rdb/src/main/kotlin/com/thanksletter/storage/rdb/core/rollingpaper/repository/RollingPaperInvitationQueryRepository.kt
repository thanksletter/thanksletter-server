package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationJpaEntity

interface RollingPaperInvitationQueryRepository {
    fun findByRollingPaperSeqAndInviteeUserSeq(
        rollingPaperSeq: Long,
        inviteeUserSeq: Long
    ): RollingPaperInvitationJpaEntity?

    fun findActiveBySeq(seq: Long): RollingPaperInvitationJpaEntity?

    fun findActiveSeqByRollingPaperIdAndInviteeUserSeq(
        rollingPaperId: String,
        inviteeUserSeq: Long
    ): Long?

    fun findActiveSeqByShareTokenAndInviteeUserSeq(
        shareToken: String,
        inviteeUserSeq: Long
    ): Long?
}
