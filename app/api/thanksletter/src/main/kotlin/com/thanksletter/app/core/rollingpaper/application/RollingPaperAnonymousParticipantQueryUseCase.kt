package com.thanksletter.app.core.rollingpaper.application

interface RollingPaperAnonymousParticipantQueryUseCase {
    fun existsAnonymousParticipantByRollingPaperSeqAndAnonymousKeyHash(
        rollingPaperSeq: Long,
        anonymousKeyHash: String
    ): Boolean
}
