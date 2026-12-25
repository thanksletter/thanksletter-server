package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperShareLinkDto

class RollingPaperShareLinkResponse(
    val shareToken: String,
    val shortUrl: String
) {

    companion object {
        fun from(shareLink: RollingPaperShareLinkDto): RollingPaperShareLinkResponse {
            return RollingPaperShareLinkResponse(
                shareToken = shareLink.shareToken,
                shortUrl = shareLink.shortUrl
            )
        }
    }
}
