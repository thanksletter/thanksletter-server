package com.thanksletter.app.core.guestnote.exception

import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED

internal class GuestNoteAlreadyAcceptedException(
    detailMessage: String?,
    cause: Throwable?
) : GuestNoteTypeException(
    codeAndMessage = GUEST_NOTE_ALREADY_ACCEPTED,
    detailMessage = detailMessage,
    cause = cause
)
