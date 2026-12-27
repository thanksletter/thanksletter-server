package com.thanksletter.app.core.note.application

import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface NoteCommandUseCase {
    fun sendNote(
        tlUser: ThanksLetterUser,
        command: NoteSendCommand
    ): Long

    fun createNoteByGuestNote(command: NoteGuestNoteCreateCommand): Long

    fun readReceivedNote(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        readAt: Instant
    )

    fun unreadReceivedNote(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        unreadAt: Instant
    )

    fun reportReceivedNote(
        tlUser: ThanksLetterUser,
        command: NoteReportCommand
    )
}
