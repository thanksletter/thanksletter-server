package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperQueryService(
    private val rollingPaperQueryRepository: RollingPaperQueryRepository
) : RollingPaperQueryUseCase {

    @Transactional(readOnly = true)
    override fun existsPersonalRollingPaperByUserSeq(userSeq: Long): Boolean {
        return rollingPaperQueryRepository.existsActivePersonalByUserSeq(userSeq = userSeq)
    }
}
