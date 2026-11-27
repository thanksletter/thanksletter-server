package com.thanksletter.storage.rdb.core.rollingpaper.repository

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperAnonymousParticipantJpaEntity

interface RollingPaperAnonymousParticipantCommandRepository {
    fun save(anonymousParticipant: RollingPaperAnonymousParticipantJpaEntity): RollingPaperAnonymousParticipantJpaEntity
}
