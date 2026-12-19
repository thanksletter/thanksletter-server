package com.thanksletter.app.core.guestnote.exception

import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_LOCKED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_SENDER_SELF
import com.thanksletter.modules.api.exception.BusinessException

sealed class GuestNoteTypeException(
    codeAndMessage: GuestNoteCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: GuestNoteCodeAndMessage): GuestNoteTypeException {
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: GuestNoteCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): GuestNoteTypeException {
            return when (codeAndMessage) {
                GUEST_NOTE_PASSWORD_MISMATCH -> GuestNotePasswordMismatchException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                GUEST_NOTE_SENDER_SELF -> GuestNoteSenderSelfException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                GUEST_NOTE_NOT_FOUND -> GuestNoteNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                GUEST_NOTE_ALREADY_ACCEPTED -> GuestNoteAlreadyAcceptedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                GUEST_NOTE_EXPIRED -> GuestNoteExpiredException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                GUEST_NOTE_LOCKED -> GuestNoteLockedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
