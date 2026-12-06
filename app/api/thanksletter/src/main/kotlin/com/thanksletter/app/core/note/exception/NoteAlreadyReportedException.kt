package com.thanksletter.app.core.note.exception

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_REPORTED

internal class NoteAlreadyReportedException(
    detailMessage: String?,
    cause: Throwable?
) : NoteTypeException(
    codeAndMessage = NOTE_ALREADY_REPORTED,
    detailMessage = detailMessage,
    cause = cause
)
