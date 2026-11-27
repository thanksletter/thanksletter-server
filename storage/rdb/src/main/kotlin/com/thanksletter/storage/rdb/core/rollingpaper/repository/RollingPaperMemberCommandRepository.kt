package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity

interface RollingPaperMemberCommandRepository {
    fun save(rollingPaperMember: RollingPaperMemberJpaEntity): RollingPaperMemberJpaEntity
}
