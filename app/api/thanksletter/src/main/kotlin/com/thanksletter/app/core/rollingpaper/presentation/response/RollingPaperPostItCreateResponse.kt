package com.thanksletter.app.core.rollingpaper.presentation.response

class RollingPaperPostItCreateResponse(
    val postItId: String
) {

    companion object {
        fun from(postItId: String): RollingPaperPostItCreateResponse {
            return RollingPaperPostItCreateResponse(postItId = postItId)
        }
    }
}
