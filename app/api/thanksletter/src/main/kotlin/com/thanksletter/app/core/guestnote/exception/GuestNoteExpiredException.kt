package com.thanksletter.app.core.guestnote.exception

import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED

internal class GuestNoteExpiredException(
    detailMessage: String?,
    cause: Throwable?
) : GuestNoteTypeException(
    codeAndMessage = GUEST_NOTE_EXPIRED,
    detailMessage = detailMessage,
    cause = cause
)
