package com.thanksletter.app.core.note.exception

import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_REPORTED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_ALREADY_SENT
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_LIMIT_EXCEEDED
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_DRAFT_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_SEND_LIMIT_EXCEEDED
import com.thanksletter.modules.api.exception.BusinessException

sealed class NoteTypeException(
    codeAndMessage: NoteCodeAndMessage,
    detailMessage: String?,
    cause: Throwable?
) : BusinessException(
    codeAndMessage = codeAndMessage,
    detailMessage = detailMessage,
    cause = cause
) {

    companion object {
        fun from(codeAndMessage: NoteCodeAndMessage): NoteTypeException {
            return of(
                codeAndMessage = codeAndMessage,
                detailMessage = null,
                cause = null
            )
        }

        fun of(
            codeAndMessage: NoteCodeAndMessage,
            detailMessage: String?,
            cause: Throwable?
        ): NoteTypeException {
            return when (codeAndMessage) {
                NOTE_ALREADY_SENT -> NoteAlreadySentException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                NOTE_NOT_FOUND -> NoteNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                NOTE_DRAFT_NOT_FOUND -> NoteDraftNotFoundException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                NOTE_ALREADY_REPORTED -> NoteAlreadyReportedException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                NOTE_DRAFT_LIMIT_EXCEEDED -> NoteDraftLimitExceededException(
                    detailMessage = detailMessage,
                    cause = cause
                )
                NOTE_SEND_LIMIT_EXCEEDED -> NoteSendLimitExceededException(
                    detailMessage = detailMessage,
                    cause = cause
                )
            }
        }
    }
}
