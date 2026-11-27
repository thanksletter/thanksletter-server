package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.FORBIDDEN
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperMemberQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperQueryService(
    private val rollingPaperQueryRepository: RollingPaperQueryRepository,
    private val rollingPaperMemberQueryRepository: RollingPaperMemberQueryRepository,
    private val rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository
) : RollingPaperQueryUseCase {

    @Transactional(readOnly = true)
    override fun findRollingPaperDetailByRollingPaperIdAndUserSeq(
        rollingPaperId: String,
        userSeq: Long
    ): RollingPaperDetailDto {
        val rollingPaper = findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperSeq = rollingPaper.seq!!
        if (!rollingPaper.isGroup() && rollingPaper.isClosedTo(userSeq = userSeq)) {
            throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
        }
        if (rollingPaper.isGroup()) {
            val member = rollingPaperMemberQueryRepository.existsActiveByRollingPaperSeqAndUserSeq(
                rollingPaperSeq = rollingPaperSeq,
                userSeq = userSeq
            )
            if (!member) {
                throw CommonException.of(
                    codeAndMessage = FORBIDDEN,
                    detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
                )
            }
        }
        val postIts = rollingPaperPostItQueryRepository.findVisibleByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq)
        val rollingPaperDetail = RollingPaperDetailDto.of(
            rollingPaper = rollingPaper,
            postIts = postIts
        )
        return rollingPaperDetail
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByRollingPaperId(rollingPaperId = rollingPaperId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByRollingPaperIdForUpdate(rollingPaperId: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findByRollingPaperIdForUpdate(rollingPaperId = rollingPaperId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }
}
