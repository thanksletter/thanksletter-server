package com.thanksletter.app.core.rollingpaper.application.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperAnonymousParticipantJpaEntity

data class RollingPaperAnonymousParticipantCreateCommand(
    val rollingPaperSeq: Long,
    val anonymousKeyHash: String
) {

    fun toEntity(): RollingPaperAnonymousParticipantJpaEntity {
        return RollingPaperAnonymousParticipantJpaEntity(
            rollingPaperSeq = rollingPaperSeq,
            anonymousKeyHash = anonymousKeyHash
        )
    }
}
