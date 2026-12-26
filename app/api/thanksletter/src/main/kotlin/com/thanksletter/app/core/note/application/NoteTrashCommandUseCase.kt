package com.thanksletter.app.core.note.application

import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface NoteTrashCommandUseCase {
    fun removeReceivedNotes(
        tlUser: ThanksLetterUser,
        command: NoteRemoveCommand
    )

    fun removeSentNotes(
        tlUser: ThanksLetterUser,
        command: NoteRemoveCommand
    )

    fun restoreTrashNotes(
        tlUser: ThanksLetterUser,
        command: NoteRestoreCommand
    )

    fun deleteTrashNotes(
        tlUser: ThanksLetterUser,
        command: NotePermanentDeleteCommand
    )

    fun emptyTrash(
        tlUser: ThanksLetterUser,
        deletedAt: Instant
    )
}
