package com.thanksletter.app.core.note.presentation

import com.thanksletter.app.core.note.application.NoteQueryUseCase
import com.thanksletter.app.core.note.facade.NoteFacade
import com.thanksletter.app.core.note.presentation.response.NoteDraftResponse
import com.thanksletter.app.core.note.presentation.response.NoteDraftSummaryResponse
import com.thanksletter.app.core.note.presentation.response.NoteReceivedDetailResponse
import com.thanksletter.app.core.note.presentation.response.NoteReceivedSummaryResponse
import com.thanksletter.app.core.note.presentation.response.NoteSentDetailResponse
import com.thanksletter.app.core.note.presentation.response.NoteSentSummaryResponse
import com.thanksletter.app.core.note.presentation.response.NoteTrashCountResponse
import com.thanksletter.app.core.note.presentation.response.NoteTrashSummaryResponse
import com.thanksletter.app.core.note.presentation.response.NoteUnreadCountResponse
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
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/notes"])
class NoteQueryApi(
    private val noteQueryService: NoteQueryUseCase,
    private val noteFacade: NoteFacade,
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

    @GetMapping(path = ["/received/search"])
    fun findReceivedNoteSummariesByKeywordAndCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestParam(name = "keyword", required = false) keyword: String?,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<NoteReceivedSummaryResponse>> {
        val now = Instant.now()
        val notes = noteQueryService.findReceivedNoteSummariesByKeywordAndCursor(
            tlUser = thanksLetterUser,
            keyword = validator.validateNoteSearchKeyword(keyword = keyword),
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

    @GetMapping(path = ["/received/unread/count"])
    fun countUnreadReceivedNotes(@LoginOnly thanksLetterUser: ThanksLetterUser): ApiResponse<NoteUnreadCountResponse> {
        val unreadCount = noteQueryService.countUnreadReceivedNotes(tlUser = thanksLetterUser)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = NoteUnreadCountResponse(unreadCount = unreadCount)
        )
    }

    @GetMapping(path = ["/sent"])
    fun findSentNoteSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<NoteSentSummaryResponse>> {
        val notes = noteQueryService.findSentNoteSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = notes.map { NoteSentSummaryResponse.from(note = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/sent/search"])
    fun findSentNoteSummariesByKeywordAndCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestParam(name = "keyword", required = false) keyword: String?,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<NoteSentSummaryResponse>> {
        val notes = noteQueryService.findSentNoteSummariesByKeywordAndCursor(
            tlUser = thanksLetterUser,
            keyword = validator.validateNoteSearchKeyword(keyword = keyword),
            cursor = cursor
        )
        val payload = notes.map { NoteSentSummaryResponse.from(note = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/sent/{noteSeq}"])
    fun findSentNoteDetailByNoteSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "noteSeq") noteSeq: Long
    ): ApiResponse<NoteSentDetailResponse> {
        validator.validateNoteSeq(noteSeq = noteSeq)
        val note = noteFacade.findSentNoteDetail(
            tlUser = thanksLetterUser,
            noteSeq = noteSeq,
            now = Instant.now()
        )
        val payload = NoteSentDetailResponse.from(result = note)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/trash"])
    fun findTrashNoteSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<NoteTrashSummaryResponse>> {
        val notes = noteQueryService.findTrashNoteSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor,
            now = Instant.now()
        )
        val payload = notes.map {
            NoteTrashSummaryResponse.of(
                note = it,
                userSeq = thanksLetterUser.userSeq
            )
        }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/trash/count"])
    fun countTrashNotes(@LoginOnly thanksLetterUser: ThanksLetterUser): ApiResponse<NoteTrashCountResponse> {
        val count = noteQueryService.countTrashNotes(tlUser = thanksLetterUser, now = Instant.now())
        return ApiResponse.of(
            codeAndMessage = OK,
            data = NoteTrashCountResponse(totalCount = count)
        )
    }

    @GetMapping(path = ["/drafts"])
    fun findNoteDraftSummaries(@LoginOnly thanksLetterUser: ThanksLetterUser): ApiResponse<List<NoteDraftSummaryResponse>> {
        val drafts = noteQueryService.findNoteDraftSummaries(
            tlUser = thanksLetterUser,
            now = Instant.now()
        )
        val payload = drafts.map { NoteDraftSummaryResponse.from(draft = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/drafts/{draftId}"])
    fun findNoteDraftByDraftId(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "draftId") draftId: String
    ): ApiResponse<NoteDraftResponse> {
        val normalizedDraftId = validator.validateNoteDraftId(draftId = draftId)
        val draft = noteFacade.findNoteDraftByDraftId(
            tlUser = thanksLetterUser,
            draftId = normalizedDraftId,
            now = Instant.now()
        )
        val payload = NoteDraftResponse.from(result = draft)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{noteSeq}"])
    fun findReceivedNoteDetailByNoteSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "noteSeq") noteSeq: Long
    ): ApiResponse<NoteReceivedDetailResponse> {
        validator.validateNoteSeq(noteSeq = noteSeq)
        val note = noteFacade.findReceivedNoteDetail(
            tlUser = thanksLetterUser,
            noteSeq = noteSeq,
            now = Instant.now()
        )
        val payload = NoteReceivedDetailResponse.from(result = note)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
