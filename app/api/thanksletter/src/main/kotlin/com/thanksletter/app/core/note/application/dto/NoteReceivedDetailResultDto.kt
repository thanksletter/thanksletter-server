package com.thanksletter.app.core.note.application.dto

import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto

data class NoteReceivedDetailResultDto(
    val note: NoteReceivedDetailDto,
    val photos: List<NotePhotoDto>
)
