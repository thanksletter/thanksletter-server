package com.thanksletter.app.core.guestnote.presentation

import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.presentation.response.GuestNotePreviewResponse
import com.thanksletter.app.core.guestnote.presentation.response.GuestNoteSentSummaryResponse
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
@RequestMapping(path = ["/api/guest-notes"])
class GuestNoteQueryApi(
    private val guestNoteQueryService: GuestNoteQueryUseCase,
    private val validator: GuestNoteClientValidator
) {

    @GetMapping(path = ["/sent"])
    fun findSentGuestNoteSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<GuestNoteSentSummaryResponse>> {
        val guestNotes = guestNoteQueryService.findSentGuestNoteSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor,
            now = Instant.now()
        )
        val payload = guestNotes.map { GuestNoteSentSummaryResponse.from(guestNote = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{linkToken}/preview"])
    fun findGuestNotePreviewByLinkToken(
        @PathVariable(name = "linkToken") linkToken: String
    ): ApiResponse<GuestNotePreviewResponse> {
        validator.validateLinkToken(linkToken = linkToken)
        val preview = guestNoteQueryService.findGuestNotePreviewByLinkToken(
            linkToken = linkToken,
            now = Instant.now()
        )
        val payload = GuestNotePreviewResponse.from(preview = preview)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
