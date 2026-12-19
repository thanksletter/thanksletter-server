package com.thanksletter.app.core.note.application.dto

import com.thanksletter.app.core.note.persistence.dto.NoteSentDetailDto

data class NoteSentDetailResultDto(
    val note: NoteSentDetailDto,
    val photos: List<NotePhotoDto>
)
