package com.thanksletter.app.core.guestnote.application

import com.thanksletter.app.core.guestnote.application.command.GuestNotePasswordFailureCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteTransferCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteAcceptResultDto
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface GuestNoteCommandUseCase {
    fun sendGuestNote(
        tlUser: ThanksLetterUser,
        command: GuestNoteSendCommand
    ): GuestNoteSendResultDto

    fun transferGuestNote(
        tlUser: ThanksLetterUser,
        command: GuestNoteTransferCommand
    ): GuestNoteAcceptResultDto

    fun deleteSentGuestNote(
        tlUser: ThanksLetterUser,
        guestNoteSeq: Long
    )

    fun recordGuestNotePasswordFailure(command: GuestNotePasswordFailureCommand)

    fun resetGuestNotePasswordFailures(
        guestNoteSeq: Long,
        resetAt: Instant
    )
}
