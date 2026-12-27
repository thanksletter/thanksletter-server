package com.thanksletter.app.core.note.application

import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface NoteDraftCommandUseCase {
    fun deleteNoteDraft(
        tlUser: ThanksLetterUser,
        draftId: String
    )

    fun saveNoteDraft(
        tlUser: ThanksLetterUser,
        command: NoteDraftSaveCommand
    )
}
