package com.thanksletter.app.core.rollingpaper.application.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperLinkStatus.OPEN
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperType.PERSONAL

data class RollingPaperCreateCommand(
    val userSeq: Long,
    val paperType: RollingPaperType,
    val title: String,
    val description: String?,
    val backgroundColor: RollingPaperBackgroundColor,
    val backgroundPattern: RollingPaperBackgroundPattern,
    val password: String?
) {

    fun isPersonal(): Boolean {
        return paperType == PERSONAL
    }

    fun toEntity(
        id: String,
        shareToken: String,
        passwordHash: String?
    ): RollingPaperJpaEntity {
        return RollingPaperJpaEntity(
            id = id,
            userSeq = userSeq,
            paperType = paperType,
            title = title,
            description = description,
            backgroundColor = backgroundColor,
            backgroundPattern = backgroundPattern,
            shareToken = shareToken,
            linkStatus = OPEN,
            passwordHash = passwordHash
        )
    }
}
