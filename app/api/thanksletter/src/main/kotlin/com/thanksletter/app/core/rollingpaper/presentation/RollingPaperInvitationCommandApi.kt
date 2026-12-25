package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationCommandUseCase
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperInvitationCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperInvitationCreateResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/rolling-papers"])
class RollingPaperInvitationCommandApi(
    private val rollingPaperFacade: RollingPaperFacade,
    private val rollingPaperInvitationCommandService: RollingPaperInvitationCommandUseCase,
    private val validator: RollingPaperClientValidator
) {

    @PostMapping(path = ["/{rollingPaperId}/invitations"])
    fun createRollingPaperInvitation(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String,
        @RequestBody request: RollingPaperInvitationCreateRequest
    ): ApiResponse<RollingPaperInvitationCreateResponse> {
        val command = validator.validateRollingPaperInvitationCreateRequest(
            rollingPaperId = rollingPaperId,
            request = request
        )
        val invitationSeq = rollingPaperInvitationCommandService.createRollingPaperInvitation(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = RollingPaperInvitationCreateResponse.from(invitationSeq = invitationSeq)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PostMapping(path = ["/invitations/{invitationSeq}/accept"])
    fun acceptRollingPaperInvitation(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "invitationSeq") invitationSeq: Long
    ): ApiResponse<Unit> {
        validator.validateRollingPaperInvitationSeq(invitationSeq = invitationSeq)
        rollingPaperFacade.acceptRollingPaperInvitation(
            tlUser = thanksLetterUser,
            invitationSeq = invitationSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/invitations/{invitationSeq}/decline"])
    fun declineRollingPaperInvitation(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "invitationSeq") invitationSeq: Long
    ): ApiResponse<Unit> {
        validator.validateRollingPaperInvitationSeq(invitationSeq = invitationSeq)
        rollingPaperFacade.declineRollingPaperInvitation(
            tlUser = thanksLetterUser,
            invitationSeq = invitationSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/{rollingPaperId}/invitations/{inviteeUserSeq}"])
    fun cancelRollingPaperInvitation(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String,
        @PathVariable(name = "inviteeUserSeq") inviteeUserSeq: Long
    ): ApiResponse<Unit> {
        validator.validateRollingPaperInvitationCancelRequest(
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = inviteeUserSeq
        )
        rollingPaperInvitationCommandService.cancelRollingPaperInvitation(
            tlUser = thanksLetterUser,
            rollingPaperId = rollingPaperId,
            inviteeUserSeq = inviteeUserSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
