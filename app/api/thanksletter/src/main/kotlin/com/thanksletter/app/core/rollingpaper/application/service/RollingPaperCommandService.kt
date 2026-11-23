package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.PERSONAL_ROLLING_PAPER_ALREADY_EXISTS
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.ID_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity.Companion.SHARE_TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperMemberJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperCommandRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberCommandRepository
import java.security.SecureRandom
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperCommandService(
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperCommandRepository: RollingPaperCommandRepository,
    private val rollingPaperMemberCommandRepository: RollingPaperMemberCommandRepository,
    private val passwordEncoder: PasswordEncoder
) : RollingPaperCommandUseCase {

    companion object {
        private val SECURE_RANDOM = SecureRandom()
    }

    @Transactional
    override fun createRollingPaper(command: RollingPaperCreateCommand): String {
        if (command.isPersonal() && rollingPaperQueryService.existsPersonalRollingPaperByUserSeq(userSeq = command.userSeq)) {
            throw RollingPaperTypeException.from(codeAndMessage = PERSONAL_ROLLING_PAPER_ALREADY_EXISTS)
        }
        val newRollingPaper = command.toEntity(
            id = generateAlphanumeric(length = ID_LENGTH),
            shareToken = generateAlphanumeric(length = SHARE_TOKEN_LENGTH),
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

    private fun generateAlphanumeric(length: Int): String {
        return RandomStringUtils.random(length, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
