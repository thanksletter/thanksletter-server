package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperInvitationSummaryResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/rolling-papers/invitations"])
class RollingPaperInvitationQueryApi(
    private val rollingPaperInvitationQueryService: RollingPaperInvitationQueryUseCase
) {

    @GetMapping(path = ["/received"])
    fun findReceivedRollingPaperInvitationSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<RollingPaperInvitationSummaryResponse>> {
        val invitations = rollingPaperInvitationQueryService.findReceivedRollingPaperInvitationSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = invitations.map { RollingPaperInvitationSummaryResponse.from(invitation = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
