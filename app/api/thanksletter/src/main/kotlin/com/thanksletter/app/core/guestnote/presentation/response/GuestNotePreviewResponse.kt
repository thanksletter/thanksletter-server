package com.thanksletter.app.core.guestnote.presentation.response

import com.thanksletter.app.core.guestnote.application.dto.query.GuestNotePreviewDto

class GuestNotePreviewResponse(
    val senderNickname: String?,
    val senderProfileImageUrl: String?
) {

    companion object {
        fun from(preview: GuestNotePreviewDto): GuestNotePreviewResponse {
            return GuestNotePreviewResponse(
                senderNickname = preview.senderNickname,
                senderProfileImageUrl = preview.senderProfileImageUrl
            )
        }
    }
}
