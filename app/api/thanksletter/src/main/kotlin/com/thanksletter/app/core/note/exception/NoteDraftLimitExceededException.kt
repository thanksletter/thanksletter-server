package com.thanksletter.app.core.note.exception

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_LIMIT_EXCEEDED

internal class NoteDraftLimitExceededException(
    detailMessage: String?,
    cause: Throwable?
) : NoteTypeException(
    codeAndMessage = NOTE_DRAFT_LIMIT_EXCEEDED,
    detailMessage = detailMessage,
    cause = cause
)
