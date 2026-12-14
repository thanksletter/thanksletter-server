package com.thanksletter.app.core.note.exception

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_SENT

internal class NoteAlreadySentException(
    detailMessage: String?,
    cause: Throwable?
) : NoteTypeException(
    codeAndMessage = NOTE_ALREADY_SENT,
    detailMessage = detailMessage,
    cause = cause
)
