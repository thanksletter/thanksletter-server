package com.thanksletter.app.core.guestnote.presentation

import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.facade.GuestNoteFacade
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteAcceptRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteOpenRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteSendRequest
import com.thanksletter.app.core.guestnote.presentation.response.GuestNoteAcceptResponse
import com.thanksletter.app.core.guestnote.presentation.response.GuestNoteOpenResponse
import com.thanksletter.app.core.guestnote.presentation.response.GuestNoteSendResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/guest-notes"])
class GuestNoteCommandApi(
    private val guestNoteCommandService: GuestNoteCommandUseCase,
    private val guestNoteFacade: GuestNoteFacade,
    private val validator: GuestNoteClientValidator
) {

    @PostMapping
    fun sendGuestNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: GuestNoteSendRequest
    ): ApiResponse<GuestNoteSendResponse> {
        val command = validator.validateGuestNoteSendRequest(
            request = request,
            sentAt = Instant.now()
        )
        val result = guestNoteFacade.sendGuestNote(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = GuestNoteSendResponse.from(result = result)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PostMapping(path = ["/{linkToken}/open"])
    fun openGuestNote(
        @PathVariable(name = "linkToken") linkToken: String,
        @RequestBody request: GuestNoteOpenRequest
    ): ApiResponse<GuestNoteOpenResponse> {
        val command = validator.validateGuestNoteOpenRequest(
            linkToken = linkToken,
            request = request,
            openedAt = Instant.now()
        )
        val result = guestNoteFacade.openGuestNote(command = command)
        val payload = GuestNoteOpenResponse.from(result = result)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @PostMapping(path = ["/{linkToken}/accept"])
    fun acceptGuestNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "linkToken") linkToken: String,
        @RequestBody request: GuestNoteAcceptRequest
    ): ApiResponse<GuestNoteAcceptResponse> {
        val command = validator.validateGuestNoteAcceptRequest(
            linkToken = linkToken,
            request = request,
            acceptedAt = Instant.now()
        )
        val result = guestNoteFacade.acceptGuestNote(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = GuestNoteAcceptResponse.from(result = result)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @DeleteMapping(path = ["/sent/{guestNoteSeq}"])
    fun deleteSentGuestNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "guestNoteSeq") guestNoteSeq: Long
    ): ApiResponse<Unit> {
        validator.validateGuestNoteSeq(guestNoteSeq = guestNoteSeq)
        guestNoteCommandService.deleteSentGuestNote(
            tlUser = thanksLetterUser,
            guestNoteSeq = guestNoteSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
