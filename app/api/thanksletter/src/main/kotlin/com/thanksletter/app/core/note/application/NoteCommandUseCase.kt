package com.thanksletter.app.core.note.application

import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface NoteCommandUseCase {
    fun sendNote(
        tlUser: ThanksLetterUser,
        command: NoteSendCommand
    ): Long
}
