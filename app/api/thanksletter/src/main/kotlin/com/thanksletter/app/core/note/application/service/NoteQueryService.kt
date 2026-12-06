package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.exception.NoteCodeAndMessage.NOTE_NOT_FOUND
import com.thanksletter.app.core.note.exception.NoteTypeException
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedDetailDto
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteSentSummaryDto
import com.thanksletter.app.core.note.persistence.dto.NoteTrashSummaryDto
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NoteQueryService(
    private val noteSummaryQueryRepository: NoteSummaryQueryRepository
) : NoteQueryUseCase {

    @Transactional(readOnly = true)
    override fun findReceivedNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NoteReceivedSummaryDto> {
        return noteSummaryQueryRepository.findReceivedByRecipientUserSeqAndCursor(
            recipientUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun findReceivedNoteDetailByNoteSeq(
        tlUser: ThanksLetterUser,
        noteSeq: Long
    ): NoteReceivedDetailDto {
        val detail = noteSummaryQueryRepository.findReceivedDetailByNoteSeqAndRecipientUserSeq(
            noteSeq = noteSeq,
            recipientUserSeq = tlUser.userSeq
        )
        return detail ?: throw NoteTypeException.from(codeAndMessage = NOTE_NOT_FOUND)
    }

    @Transactional(readOnly = true)
    override fun findSentNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NoteSentSummaryDto> {
        return noteSummaryQueryRepository.findSentBySenderUserSeqAndCursor(
            senderUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
    }

    @Transactional(readOnly = true)
    override fun findTrashNoteSummariesByCursor(
        tlUser: ThanksLetterUser,
        cursor: Cursor
    ): List<NoteTrashSummaryDto> {
        return noteSummaryQueryRepository.findTrashByRecipientUserSeqAndCursor(
            recipientUserSeq = tlUser.userSeq,
            index = cursor.index,
            size = cursor.limit
        )
    }
}
