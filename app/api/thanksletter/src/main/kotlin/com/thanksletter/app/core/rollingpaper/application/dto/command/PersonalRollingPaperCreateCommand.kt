package com.thanksletter.app.core.rollingpaper.application.dto.command

import com.thanksletter.domain.rollingpaper.RollingPaperType.PERSONAL
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundColor.SKY
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperBackgroundPattern.DOTS

data class PersonalRollingPaperCreateCommand(
    val userSeq: Long
) {

    companion object {
        private const val TITLE = "내 롤링 페이퍼"
    }

    fun toRollingPaperCreateCommand(): RollingPaperCreateCommand {
        return RollingPaperCreateCommand(
            userSeq = userSeq,
            paperType = PERSONAL,
            title = TITLE,
            description = null,
            backgroundColor = SKY,
            backgroundPattern = DOTS,
            password = null
        )
    }
}
