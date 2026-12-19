package com.thanksletter.app.core.rollingpaper.presentation.response

class RollingPaperFriendResponse(
    val shareToken: String
) {

    companion object {
        fun from(shareToken: String): RollingPaperFriendResponse {
            return RollingPaperFriendResponse(shareToken = shareToken)
        }
    }
}
