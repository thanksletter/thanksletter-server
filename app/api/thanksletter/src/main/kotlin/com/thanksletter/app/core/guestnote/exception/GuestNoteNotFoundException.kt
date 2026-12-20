package com.thanksletter.app.core.guestnote.exception

import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND

internal class GuestNoteNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : GuestNoteTypeException(
    codeAndMessage = GUEST_NOTE_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
