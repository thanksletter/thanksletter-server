package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.persistence.NoteSummaryQueryRepository
import com.thanksletter.app.core.note.persistence.dto.NoteReceivedSummaryDto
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
}
