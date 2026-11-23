package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.common.generator.RandomStringGenerator
import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperCommandService(
    private val rollingPaperCommandRepository: RollingPaperCommandRepository,
    private val rollingPaperMemberCommandRepository: RollingPaperMemberCommandRepository,
    private val randomStringGenerator: RandomStringGenerator,
    private val passwordEncoder: PasswordEncoder
) : RollingPaperCommandUseCase {

    companion object {
        private const val ID_LENGTH = 10
        private const val SHARE_TOKEN_LENGTH = 32
        private const val ROLLING_PAPER_CREATION_TIMEOUT_SECONDS = 3
    }

    @Transactional(timeout = ROLLING_PAPER_CREATION_TIMEOUT_SECONDS)
    override fun createRollingPaper(command: RollingPaperCreateCommand): String {
        val newRollingPaper = command.toEntity(
            id = randomStringGenerator.generateAlphanumeric(length = ID_LENGTH),
            shareToken = randomStringGenerator.generateAlphanumeric(length = SHARE_TOKEN_LENGTH),
            passwordHash = command.password?.let { passwordEncoder.encode(it) }
        )
        val rollingPaper = rollingPaperCommandRepository.save(rollingPaper = newRollingPaper)
        if (rollingPaper.isGroup()) {
            rollingPaperMemberCommandRepository.save(
                rollingPaperMember = RollingPaperMemberJpaEntity(
                    rollingPaperSeq = rollingPaper.seq!!,
                    userSeq = command.userSeq
                )
            )
        }
        return rollingPaper.id
    }
}
