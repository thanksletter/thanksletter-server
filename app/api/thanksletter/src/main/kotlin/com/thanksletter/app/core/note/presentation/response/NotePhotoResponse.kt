package com.thanksletter.app.core.note.presentation.response

import com.thanksletter.app.core.note.application.dto.query.NotePhotoDto

class NotePhotoResponse(
    val fileId: String,
    val url: String
) {

    companion object {
        fun from(photo: NotePhotoDto): NotePhotoResponse {
            return NotePhotoResponse(
                fileId = photo.fileId,
                url = photo.url
            )
        }
    }
}
