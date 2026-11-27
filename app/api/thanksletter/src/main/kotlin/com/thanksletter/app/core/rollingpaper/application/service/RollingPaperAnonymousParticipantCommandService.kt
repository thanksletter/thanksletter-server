package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperAnonymousParticipantCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperAnonymousParticipantQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperAnonymousParticipantCreateCommand
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperAnonymousParticipantCommandRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperAnonymousParticipantCommandService(
    private val rollingPaperAnonymousParticipantQueryService: RollingPaperAnonymousParticipantQueryUseCase,
    private val rollingPaperAnonymousParticipantCommandRepository: RollingPaperAnonymousParticipantCommandRepository
) : RollingPaperAnonymousParticipantCommandUseCase {

    @Transactional
    override fun registerAnonymousParticipant(command: RollingPaperAnonymousParticipantCreateCommand) {
        val exists = rollingPaperAnonymousParticipantQueryService.existsAnonymousParticipantByRollingPaperSeqAndAnonymousKeyHash(
            rollingPaperSeq = command.rollingPaperSeq,
            anonymousKeyHash = command.anonymousKeyHash
        )
        if (exists) {
            return
        }
        rollingPaperAnonymousParticipantCommandRepository.save(anonymousParticipant = command.toEntity())
    }
}
