package com.thanksletter.app.core.friend.presentation.response

import com.thanksletter.app.core.friend.application.dto.query.FriendInvitationPreviewDto

class FriendInvitationPreviewResponse(
    val inviterNickname: String?,
    val inviterProfileImageUrl: String?
) {

    companion object {
        fun from(preview: FriendInvitationPreviewDto): FriendInvitationPreviewResponse {
            return FriendInvitationPreviewResponse(
                inviterNickname = preview.inviterNickname,
                inviterProfileImageUrl = preview.inviterProfileImageUrl
            )
        }
    }
}
