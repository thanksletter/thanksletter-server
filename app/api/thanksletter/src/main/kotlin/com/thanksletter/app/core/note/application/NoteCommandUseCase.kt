package com.thanksletter.app.core.note.application

import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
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

    fun deleteNoteDraft(
        tlUser: ThanksLetterUser,
        draftId: String
    )

    fun saveNoteDraft(
        tlUser: ThanksLetterUser,
        command: NoteDraftSaveCommand
    )

    fun reportReceivedNote(
        tlUser: ThanksLetterUser,
        command: NoteReportCommand
    )
}
