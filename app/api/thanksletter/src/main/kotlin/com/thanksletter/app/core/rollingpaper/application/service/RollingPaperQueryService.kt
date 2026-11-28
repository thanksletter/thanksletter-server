package com.thanksletter.app.core.rollingpaper.application.service

import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperSummaryDto
import com.thanksletter.app.core.rollingpaper.application.validator.RollingPaperValidator
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperCodeAndMessage.ROLLING_PAPER_NOT_FOUND
import com.thanksletter.app.core.rollingpaper.exception.RollingPaperTypeException
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperPostItQueryRepository
import com.thanksletter.storage.rdb.core.rollingpaper.repository.RollingPaperQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RollingPaperQueryService(
    private val rollingPaperQueryRepository: RollingPaperQueryRepository,
    private val rollingPaperPostItQueryRepository: RollingPaperPostItQueryRepository,
    private val validator: RollingPaperValidator
) : RollingPaperQueryUseCase {

    @Transactional(readOnly = true)
    override fun findRollingPaperDetailByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): RollingPaperDetailDto {
        val rollingPaper = findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateOwnerOrMember(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
        )
        val postIts = rollingPaperPostItQueryRepository.findVisibleByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!)
        val rollingPaperDetail = RollingPaperDetailDto.of(
            rollingPaper = rollingPaper,
            postIts = postIts,
            userSeq = tlUser.userSeq
        )
        return rollingPaperDetail
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperDetailByShareTokenAndUser(
        shareToken: String,
        tlUser: ThanksLetterUser
    ): RollingPaperDetailDto {
        val rollingPaper = findRollingPaperEntityByShareToken(shareToken = shareToken)
        validator.validateParticipant(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "롤링 페이퍼를 조회할 권한이 없습니다."
        )
        val postIts = rollingPaperPostItQueryRepository.findVisibleByRollingPaperSeq(rollingPaperSeq = rollingPaper.seq!!)
        val rollingPaperDetail = RollingPaperDetailDto.of(
            rollingPaper = rollingPaper,
            postIts = postIts,
            userSeq = tlUser.userSeq
        )
        return rollingPaperDetail
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<RollingPaperSummaryDto> {
        val personalRollingPaper = if (cursor.index == null) {
            rollingPaperQueryRepository.findActivePersonalByUserSeq(userSeq = tlUser.userSeq)
        } else {
            null
        }
        val groupRollingPapers = rollingPaperQueryRepository.findActiveGroupsByMemberUserSeqAndCursor(
            memberUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
        val rollingPapers = listOfNotNull(personalRollingPaper) + groupRollingPapers
        val rollingPaperSummaries = rollingPapers.map { RollingPaperSummaryDto.from(rollingPaper = it) }
        return rollingPaperSummaries
    }

    @Transactional(readOnly = true)
    override fun findShareTokenByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): String {
        val rollingPaper = findRollingPaperEntityByRollingPaperId(rollingPaperId = rollingPaperId)
        validator.validateOwner(
            rollingPaper = rollingPaper,
            tlUser = tlUser,
            detailMessage = "공유 링크를 조회할 권한이 없습니다."
        )
        return rollingPaper.shareToken
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByShareToken(shareToken: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByShareToken(shareToken = shareToken)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByRollingPaperId(rollingPaperId = rollingPaperId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findRollingPaperEntityByRollingPaperSeq(rollingPaperSeq: Long): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByRollingPaperSeq(rollingPaperSeq = rollingPaperSeq)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional
    override fun findRollingPaperEntityByShareTokenForShare(shareToken: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findActiveByShareTokenForShare(shareToken = shareToken)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }

    @Transactional
    override fun findRollingPaperEntityByRollingPaperIdForUpdate(rollingPaperId: String): RollingPaperJpaEntity {
        return rollingPaperQueryRepository.findByRollingPaperIdForUpdate(rollingPaperId = rollingPaperId)
            ?: throw RollingPaperTypeException.from(codeAndMessage = ROLLING_PAPER_NOT_FOUND)
    }
}
