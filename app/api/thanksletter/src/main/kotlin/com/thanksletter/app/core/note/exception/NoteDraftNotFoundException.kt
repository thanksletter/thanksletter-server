package com.thanksletter.app.core.note.exception

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_NOT_FOUND

internal class NoteDraftNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : NoteTypeException(
    codeAndMessage = NOTE_DRAFT_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
