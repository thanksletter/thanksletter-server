package com.thanksletter.app.core.rollingpaper.application.command

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItReportJpaEntity
import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItReportReason

data class RollingPaperPostItReportCommand(
    val postItId: String,
    val reasonCode: RollingPaperPostItReportReason,
    val detail: String?
) {

    fun toEntity(
        rollingPaperPostItSeq: Long,
        reporterUserSeq: Long
    ): RollingPaperPostItReportJpaEntity {
        return RollingPaperPostItReportJpaEntity(
            rollingPaperPostItSeq = rollingPaperPostItSeq,
            reporterUserSeq = reporterUserSeq,
            reasonCode = reasonCode,
            detail = detail
        )
    }
}
