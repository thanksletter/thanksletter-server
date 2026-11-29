package com.thanksletter.app.core.rollingpaper.presentation.request

import com.thanksletter.domain.rollingpaper.RollingPaperPostItReportReason

data class RollingPaperPostItReportRequest(
    val reasonCode: RollingPaperPostItReportReason,
    val detail: String?
)
