package com.thanksletter.app.core.note.presentation

import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.presentation.response.NoteReceivedDetailResponse
import com.thanksletter.app.core.note.presentation.response.NoteReceivedSummaryResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/notes"])
class NoteQueryApi(
    private val noteQueryService: NoteQueryUseCase,
    private val noteCommandService: NoteCommandUseCase,
    private val validator: NoteClientValidator
) {

    @GetMapping(path = ["/received"])
    fun findReceivedNoteSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<NoteReceivedSummaryResponse>> {
        val now = Instant.now()
        val notes = noteQueryService.findReceivedNoteSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = notes.map {
            NoteReceivedSummaryResponse.of(
                note = it,
                now = now
            )
        }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{noteSeq}"])
    fun readReceivedNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "noteSeq") noteSeq: Long
    ): ApiResponse<NoteReceivedDetailResponse> {
        validator.validateNoteSeq(noteSeq = noteSeq)
        val note = noteCommandService.readReceivedNote(
            tlUser = thanksLetterUser,
            noteSeq = noteSeq,
            readAt = Instant.now()
        )
        val payload = NoteReceivedDetailResponse.from(note = note)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
