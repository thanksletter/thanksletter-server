package com.thanksletter.app.core.rollingpaper.application.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperLinkStatus.OPEN
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType

data class RollingPaperCreateCommand(
    val userSeq: Long,
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val password: String?
) {

    fun toEntity(
        rollingPaperId: String,
        shareToken: String,
        passwordHash: String?
    ): RollingPaperJpaEntity {
        return RollingPaperJpaEntity(
            rollingPaperId = rollingPaperId,
            userSeq = userSeq,
            paperType = paperType,
            _title = title,
            _description = description,
            _backgroundColor = backgroundColor,
            _backgroundPattern = backgroundPattern,
            _shareToken = shareToken,
            _linkStatus = OPEN,
            passwordHash = passwordHash
        )
    }
}
