package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperInvitationJpaEntity

interface RollingPaperInvitationCommandRepository {
    fun save(rollingPaperInvitation: RollingPaperInvitationJpaEntity): RollingPaperInvitationJpaEntity
}
