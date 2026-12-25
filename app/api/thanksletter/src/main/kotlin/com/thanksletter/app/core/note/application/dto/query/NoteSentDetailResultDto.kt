package com.thanksletter.app.core.note.application.dto.query

import com.thanksletter.app.core.note.persistence.dto.NoteSentDetailDto

data class NoteSentDetailResultDto(
    val note: NoteSentDetailDto,
    val photos: List<NotePhotoDto>
)
