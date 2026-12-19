package com.thanksletter.app.core.guestnote.exception

import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_SENDER_SELF

internal class GuestNoteSenderSelfException(
    detailMessage: String?,
    cause: Throwable?
) : GuestNoteTypeException(
    codeAndMessage = GUEST_NOTE_SENDER_SELF,
    detailMessage = detailMessage,
    cause = cause
)
