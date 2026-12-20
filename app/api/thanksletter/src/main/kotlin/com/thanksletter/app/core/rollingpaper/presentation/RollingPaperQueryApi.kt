package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperInvitationQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperDetailResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperFriendResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperMemberResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperPendingInvitationResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperShareLinkPreviewResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperSharePreviewResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperSummaryResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/rolling-papers"])
class RollingPaperQueryApi(
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val rollingPaperInvitationQueryService: RollingPaperInvitationQueryUseCase,
    private val validator: RollingPaperClientValidator
) {

    @GetMapping
    fun findRollingPaperSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<RollingPaperSummaryResponse>> {
        val rollingPaperSummaries = rollingPaperQueryService.findRollingPaperSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = rollingPaperSummaries.map {
            RollingPaperSummaryResponse.of(
                rollingPaperSummary = it,
                userSeq = thanksLetterUser.userSeq
            )
        }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{rollingPaperId}"])
    fun findRollingPaperDetailByRollingPaperId(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<RollingPaperDetailResponse> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = thanksLetterUser
        )
        val payload = RollingPaperDetailResponse.from(rollingPaperDetail = rollingPaperDetail)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{rollingPaperId}/invitations"])
    fun findPendingRollingPaperInvitationsByRollingPaperId(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<List<RollingPaperPendingInvitationResponse>> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val inviteeUserSeqs = rollingPaperInvitationQueryService.findPendingRollingPaperInviteeUserSeqs(
            tlUser = thanksLetterUser,
            rollingPaperId = rollingPaperId
        )
        val payload = inviteeUserSeqs.map { RollingPaperPendingInvitationResponse.from(inviteeUserSeq = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/{rollingPaperId}/members"])
    fun findRollingPaperMembersByRollingPaperId(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<List<RollingPaperMemberResponse>> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val members = rollingPaperQueryService.findRollingPaperMembersByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = thanksLetterUser
        )
        val payload = members.map { RollingPaperMemberResponse.from(member = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/friends/{friendUserSeq}"])
    fun findFriendRollingPaperByFriendUserSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "friendUserSeq") friendUserSeq: Long
    ): ApiResponse<RollingPaperFriendResponse> {
        validator.validateFriendUserSeq(friendUserSeq = friendUserSeq)
        val shareToken = rollingPaperQueryService.findFriendShareTokenByFriendUserSeqAndUser(
            friendUserSeq = friendUserSeq,
            tlUser = thanksLetterUser
        )
        val payload = RollingPaperFriendResponse.from(shareToken = shareToken)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/shared/{shareToken}"])
    fun findRollingPaperDetailByShareToken(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "shareToken") shareToken: String
    ): ApiResponse<RollingPaperDetailResponse> {
        validator.validateShareToken(shareToken = shareToken)
        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByShareTokenAndUser(
            shareToken = shareToken,
            tlUser = thanksLetterUser
        )
        val payload = RollingPaperDetailResponse.from(rollingPaperDetail = rollingPaperDetail)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/shared/{shareToken}/preview"])
    fun findRollingPaperSharePreviewByShareToken(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "shareToken") shareToken: String
    ): ApiResponse<RollingPaperSharePreviewResponse> {
        validator.validateShareToken(shareToken = shareToken)
        val preview = rollingPaperQueryService.findRollingPaperSharePreviewByShareTokenAndUser(
            shareToken = shareToken,
            tlUser = thanksLetterUser
        )
        val payload = RollingPaperSharePreviewResponse.from(preview = preview)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/share/{shareToken}/preview"])
    fun findRollingPaperShareLinkPreviewByShareToken(
        @PathVariable(name = "shareToken") shareToken: String
    ): ApiResponse<RollingPaperShareLinkPreviewResponse> {
        validator.validateShareToken(shareToken = shareToken)
        val preview = rollingPaperQueryService.findRollingPaperShareLinkPreviewByShareToken(shareToken = shareToken)
        val payload = RollingPaperShareLinkPreviewResponse.from(preview = preview)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
