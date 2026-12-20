package com.thanksletter.app.core.note.application

import com.thanksletter.app.core.note.persistence.dto.NoteDraftDto
import com.thanksletter.app.core.note.persistence.dto.NoteDraftSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant

interface NoteQueryUseCase {
    fun findReceivedNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NoteReceivedSummaryDto>

    fun findReceivedNoteSummariesByKeywordAndCursor(
        tlUser: ThanksLetterUser,
        keyword: String,
        cursor: Cursor
    ): List<NoteReceivedSummaryDto>

    fun countUnreadReceivedNotes(tlUser: ThanksLetterUser): Long

    fun findReceivedNoteDetailByNoteSeq(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        now: Instant
    ): NoteReceivedDetailDto

    fun findSentNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NoteSentSummaryDto>

    fun findSentNoteSummariesByKeywordAndCursor(
        tlUser: ThanksLetterUser,
        keyword: String,
        cursor: Cursor
    ): List<NoteSentSummaryDto>

    fun findSentNoteDetailByNoteSeq(
        tlUser: ThanksLetterUser,
        noteSeq: Long,
        now: Instant
    ): NoteSentDetailDto

    fun findTrashNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor,
        now: Instant
    ): List<NoteTrashSummaryDto>

    fun countTrashNotes(tlUser: ThanksLetterUser, now: Instant): Long

    fun findNoteDraftByDraftId(
        tlUser: ThanksLetterUser,
        draftId: String,
        now: Instant
    ): NoteDraftDto

    fun findNoteDraftSummaries(
        tlUser: ThanksLetterUser,
        now: Instant
    ): List<NoteDraftSummaryDto>
}
