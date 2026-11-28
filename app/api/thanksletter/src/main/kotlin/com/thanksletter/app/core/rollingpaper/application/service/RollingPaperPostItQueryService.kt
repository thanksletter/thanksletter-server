package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItQueryUseCase
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.POST_IT_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.domain.rollingpaper.RollingPaper
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperPostItQueryService(
    private val rollingPaperQueryRepository: RollingPaperQueryRepository,
    private val rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository
) : RollingPaperPostItQueryUseCase {

    @Transactional(readOnly = true)
    override fun findPostItEntityByPostItId(postItId: String): RollingPaperPostItJpaEntity {
        val postItEntity = rollingPaperPostItQueryRepository.findByPostItId(postItId = postItId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        return postItEntity
    }

    @Transactional
    override fun findPostItEntityByPostItIdForUpdate(postItId: String): RollingPaperPostItJpaEntity {
        val postItEntity = rollingPaperPostItQueryRepository.findByPostItIdForUpdate(postItId = postItId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        return postItEntity
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperBySeq(rollingPaperSeq: Long): RollingPaper {
        val rollingPaperEntity = rollingPaperQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq)
            ?: throw RollingPaperTypeException.from(codeAndMessage = POST_IT_NOT_FOUND)
        return rollingPaperEntity.toRollingPaper()
    }
}
