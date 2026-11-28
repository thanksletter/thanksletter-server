package com.thanksletter.app.core.rollingpaper.presentation.request

import com.thanksletter.storage.rdb.core.rollingpaper.entity.RollingPaperPostItReportReason

data class RollingPaperPostItReportRequest(
    val reasonCode: RollingPaperPostItReportReason,
    val detail: String?
)
