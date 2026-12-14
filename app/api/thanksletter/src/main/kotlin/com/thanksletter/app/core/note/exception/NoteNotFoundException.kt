package com.thanksletter.app.core.note.exception

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND

internal class NoteNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : NoteTypeException(
    codeAndMessage = NOTE_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
