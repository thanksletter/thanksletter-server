package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperQueryService(
    private val rollingPaperQueryRepository: RollingPaperQueryRepository
) : RollingPaperQueryUseCase {

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByRollingPaperId(rollingPaperId = rollingPaperId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }
}
