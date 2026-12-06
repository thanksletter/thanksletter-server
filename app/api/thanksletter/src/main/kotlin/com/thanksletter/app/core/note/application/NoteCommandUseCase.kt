package com.thanksletter.app.core.note.application

import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface NoteCommandUseCase {
    fun sendNote(
        tlUser: ThanksLetterUser,
        command: NoteSendCommand
    ): Long

    fun readReceivedNote(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        readAt: Instant
    ): NoteReceivedDetailDto
}
