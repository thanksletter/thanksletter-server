package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperAnonymousParticipantQueryUseCase
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperAnonymousParticipantQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperAnonymousParticipantQueryService(
    private val rollingPaperAnonymousParticipantQueryRepository: RollingPaperAnonymousParticipantQueryRepository
) : RollingPaperAnonymousParticipantQueryUseCase {

    @Transactional(readOnly = true)
    override fun existsAnonymousParticipantByRollingPaperSeqAndAnonymousKeyHash(
        rollingPaperSeq: Long,
        anonymousKeyHash: String
    ): Boolean {
        val exists = rollingPaperAnonymousParticipantQueryRepository.existsActiveByRollingPaperSeqAndAnonymousKeyHash(
            rollingPaperSeq = rollingPaperSeq,
            anonymousKeyHash = anonymousKeyHash
        )
        return exists
    }
}
