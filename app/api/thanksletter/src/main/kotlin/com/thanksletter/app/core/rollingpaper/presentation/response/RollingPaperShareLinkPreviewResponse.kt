package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.query.RollingPaperShareLinkPreviewDto

class RollingPaperShareLinkPreviewResponse(
    val title: String,
    val ownerNickname: String?,
    val ownerProfileImageUrl: String?
) {

    companion object {
        fun from(preview: RollingPaperShareLinkPreviewDto): RollingPaperShareLinkPreviewResponse {
            return RollingPaperShareLinkPreviewResponse(
                title = preview.title,
                ownerNickname = preview.ownerNickname,
                ownerProfileImageUrl = preview.ownerProfileImageUrl
            )
        }
    }
}
