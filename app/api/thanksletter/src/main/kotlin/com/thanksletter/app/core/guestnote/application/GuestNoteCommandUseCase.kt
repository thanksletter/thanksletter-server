package com.thanksletter.app.core.guestnote.application

import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptResultDto
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNotePasswordFailureCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteTransferCommand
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
