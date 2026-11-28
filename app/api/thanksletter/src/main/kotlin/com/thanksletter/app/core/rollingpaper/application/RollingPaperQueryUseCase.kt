package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperDetailDto
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity

interface RollingPaperQueryUseCase {
    fun findRollingPaperDetailByRollingPaperIdAndUser(
        rollingPaperId: String,
        tlUser: ThanksLetterUser
    ): RollingPaperDetailDto

    fun findRollingPaperEntityByRollingPaperId(rollingPaperId: String): RollingPaperJpaEntity

    fun findRollingPaperEntityByRollingPaperSeq(rollingPaperSeq: Long): RollingPaperJpaEntity

    fun findRollingPaperEntityByRollingPaperIdForUpdate(rollingPaperId: String): RollingPaperJpaEntity
}
