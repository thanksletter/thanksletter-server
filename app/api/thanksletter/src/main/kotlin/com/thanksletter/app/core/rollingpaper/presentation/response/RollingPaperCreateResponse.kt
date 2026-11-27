package com.thanksletter.app.core.rollingpaper.presentation.response

class RollingPaperCreateResponse(
    val rollingPaperId: String
) {

    companion object {
        fun from(rollingPaperId: String): RollingPaperCreateResponse {
            return RollingPaperCreateResponse(rollingPaperId = rollingPaperId)
        }
    }
}
