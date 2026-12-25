package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperRestoreCommand
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperJoinRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperLinkStatusUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperCreateResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperShareFriendResponse
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperShareLinkResponse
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
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/rolling-papers"])
class RollingPaperCommandApi(
    private val rollingPaperFacade: RollingPaperFacade,
    private val rollingPaperCommandService: RollingPaperCommandUseCase,
    private val validator: RollingPaperClientValidator
) {

    @PostMapping
    fun createRollingPaper(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: RollingPaperCreateRequest
    ): ApiResponse<RollingPaperCreateResponse> {
        val command = validator.validateRollingPaperCreateRequest(
            userSeq = thanksLetterUser.userSeq,
            request = request
        )
        val rollingPaperId = rollingPaperCommandService.createRollingPaper(command = command)
        val payload = RollingPaperCreateResponse.from(rollingPaperId = rollingPaperId)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PutMapping(path = ["/{rollingPaperId}"])
    fun updateRollingPaper(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String,
        @RequestBody request: RollingPaperUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateRollingPaperUpdateRequest(
            rollingPaperId = rollingPaperId,
            request = request
        )
        rollingPaperCommandService.updateRollingPaper(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/{rollingPaperId}/link-status"])
    fun updateRollingPaperLinkStatus(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String,
        @RequestBody request: RollingPaperLinkStatusUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateRollingPaperLinkStatusUpdateRequest(
            rollingPaperId = rollingPaperId,
            request = request
        )
        rollingPaperCommandService.updateRollingPaperLinkStatus(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/{rollingPaperId}/share-link"])
    fun issueRollingPaperShareLink(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<RollingPaperShareLinkResponse> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val shareLink = rollingPaperFacade.issueRollingPaperShareLink(
            tlUser = thanksLetterUser,
            rollingPaperId = rollingPaperId
        )
        val payload = RollingPaperShareLinkResponse.from(shareLink = shareLink)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @PostMapping(path = ["/{rollingPaperId}/share-token"])
    fun reissueRollingPaperShareToken(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<RollingPaperShareLinkResponse> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val shareLink = rollingPaperFacade.reissueRollingPaperShareLink(
            tlUser = thanksLetterUser,
            rollingPaperId = rollingPaperId
        )
        val payload = RollingPaperShareLinkResponse.from(shareLink = shareLink)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @DeleteMapping(path = ["/{rollingPaperId}"])
    fun deleteRollingPaper(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<Unit> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val command = RollingPaperDeleteCommand(
            rollingPaperId = rollingPaperId,
            deletedAt = Instant.now()
        )
        rollingPaperCommandService.deleteRollingPaper(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/{rollingPaperId}/restore"])
    fun restoreRollingPaper(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<Unit> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val command = RollingPaperRestoreCommand(
            rollingPaperId = rollingPaperId,
            restoredAt = Instant.now()
        )
        rollingPaperCommandService.restoreRollingPaper(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/shared/{shareToken}/join"])
    fun joinRollingPaperByShareToken(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "shareToken") shareToken: String,
        @RequestBody request: RollingPaperJoinRequest
    ): ApiResponse<RollingPaperCreateResponse> {
        val command = validator.validateRollingPaperJoinRequest(
            shareToken = shareToken,
            request = request,
            joinedAt = Instant.now()
        )
        val rollingPaperId = rollingPaperFacade.joinRollingPaperByShareToken(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = RollingPaperCreateResponse.from(rollingPaperId = rollingPaperId)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @PostMapping(path = ["/shared/{shareToken}/friend"])
    fun createFriendByShareToken(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "shareToken") shareToken: String
    ): ApiResponse<RollingPaperShareFriendResponse> {
        validator.validateShareToken(shareToken = shareToken)
        val shareFriend = rollingPaperFacade.createFriendByShareToken(
            tlUser = thanksLetterUser,
            shareToken = shareToken
        )
        val payload = RollingPaperShareFriendResponse.from(shareFriend = shareFriend)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @PostMapping(path = ["/{rollingPaperId}/leave"])
    fun leaveRollingPaper(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<Unit> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        rollingPaperCommandService.leaveRollingPaper(
            tlUser = thanksLetterUser,
            rollingPaperId = rollingPaperId
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/{rollingPaperId}/members/{memberUserSeq}"])
    fun removeRollingPaperMember(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String,
        @PathVariable(name = "memberUserSeq") memberUserSeq: Long
    ): ApiResponse<Unit> {
        validator.validateRollingPaperMemberRemoveRequest(
            rollingPaperId = rollingPaperId,
            memberUserSeq = memberUserSeq
        )
        rollingPaperCommandService.removeRollingPaperMember(
            tlUser = thanksLetterUser,
            rollingPaperId = rollingPaperId,
            memberUserSeq = memberUserSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
