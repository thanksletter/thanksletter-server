package com.thanksletter.app.core.note.application.dto.query

import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto

data class NoteDraftResultDto(
    val draft: NoteDraftDto,
    val photos: List<NotePhotoDto>
)
