package com.thanksletter.app.core.rollingpaper.presentation.response

import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperShareFriendDto

class RollingPaperShareFriendResponse(
    val friendAdded: Boolean,
    val ownerNickname: String
) {

    companion object {
        fun from(shareFriend: RollingPaperShareFriendDto): RollingPaperShareFriendResponse {
            return RollingPaperShareFriendResponse(
                friendAdded = shareFriend.friendAdded,
                ownerNickname = shareFriend.ownerNickname
            )
        }
    }
}
