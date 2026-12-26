package com.thanksletter.app.core.note.exception

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_SEND_LIMIT_EXCEEDED

internal class NoteSendLimitExceededException(
    detailMessage: String?,
    cause: Throwable?
) : NoteTypeException(
    codeAndMessage = NOTE_SEND_LIMIT_EXCEEDED,
    detailMessage = detailMessage,
    cause = cause
)
