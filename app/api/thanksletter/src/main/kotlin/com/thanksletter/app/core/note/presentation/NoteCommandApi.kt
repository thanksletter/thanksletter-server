package com.thanksletter.app.core.note.presentation

import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.app.core.note.presentation.response.NoteSendResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/notes"])
class NoteCommandApi(
    private val noteCommandService: NoteCommandUseCase,
    private val validator: NoteClientValidator
) {

    @PostMapping
    fun sendNote(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: NoteSendRequest
    ): ApiResponse<NoteSendResponse> {
        val command = validator.validateNoteSendRequest(request = request)
        val noteSeq = noteCommandService.sendNote(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = NoteSendResponse.from(noteSeq = noteSeq)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }
}
