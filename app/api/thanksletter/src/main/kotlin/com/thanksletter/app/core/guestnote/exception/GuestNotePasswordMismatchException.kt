package com.thanksletter.app.core.guestnote.exception

import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH

internal class GuestNotePasswordMismatchException(
    detailMessage: String?,
    cause: Throwable?
) : GuestNoteTypeException(
    codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH,
    detailMessage = detailMessage,
    cause = cause
)
