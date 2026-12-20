package com.thanksletter.app.core.guestnote.presentation

import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.presentation.response.GuestNotePreviewResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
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
