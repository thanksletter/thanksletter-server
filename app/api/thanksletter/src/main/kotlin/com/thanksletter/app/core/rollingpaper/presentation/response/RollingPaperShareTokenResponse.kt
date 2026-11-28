package com.thanksletter.app.core.rollingpaper.presentation.response

class RollingPaperShareTokenResponse(
    val shareToken: String
) {

    companion object {
        fun from(shareToken: String): RollingPaperShareTokenResponse {
            return RollingPaperShareTokenResponse(shareToken = shareToken)
        }
    }
}
