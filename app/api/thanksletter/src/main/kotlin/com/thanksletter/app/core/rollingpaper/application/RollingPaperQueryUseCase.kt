package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperDetailDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperMemberDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperShareLinkPreviewDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperShareOwnerDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperSharePreviewDto
import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity

interface RollingPaperQueryUseCase {
    fun findRollingPaperDetailByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): RollingPaperDetailDto

    fun findRollingPaperDetailByShareTokenAndUser(
        shareToken: String,
        tlUser: ThanksLetterUser
    ): RollingPaperDetailDto

    fun findRollingPaperSharePreviewByShareTokenAndUser(
        shareToken: String,
        tlUser: ThanksLetterUser
    ): RollingPaperSharePreviewDto

    fun findRollingPaperShareLinkPreviewByShareToken(shareToken: String): RollingPaperShareLinkPreviewDto

    fun findShareLinkOwnerByShareToken(shareToken: String): RollingPaperShareOwnerDto

    fun findRollingPaperMembersByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): List<RollingPaperMemberDto>

    fun findRollingPaperSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<RollingPaperSummaryDto>

    fun findShareTokenByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): String

    fun findFriendShareTokenByFriendUserSeqAndUser(
        friendUserSeq: Long,
        tlUser: ThanksLetterUser
    ): String

    fun validateRollingPaperCursorParticipant(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    )

    fun findRollingPaperEntityByShareToken(shareToken: String): RollingPaperJpaEntity

    fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity

    fun findRollingPaperEntityByRollingPaperSeq(rollingPaperSeq: Long): RollingPaperJpaEntity

    fun findRollingPaperEntityIncludingDeletedByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity
}
