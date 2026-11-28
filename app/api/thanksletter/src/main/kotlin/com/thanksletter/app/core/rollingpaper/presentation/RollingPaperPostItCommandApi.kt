package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItLayoutUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItReportCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperPostItFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItLayoutUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItReportRequest
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItUpdateRequest
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperPostItCreateResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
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
class RollingPaperPostItCommandApi(
    private val rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase,
    private val rollingPaperPostItFacade: RollingPaperPostItFacade,
    private val validator: RollingPaperClientValidator
) {

    @PostMapping(path = ["/{rollingPaperId}/post-its"])
    fun createRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String,
        @RequestBody request: RollingPaperPostItCreateRequest
    ): ApiResponse<RollingPaperPostItCreateResponse> {
        validator.validateRollingPaperPostItCreateRequest(
            rollingPaperId = rollingPaperId,
            request = request
        )
        val command = RollingPaperPostItCreateCommand(
            rollingPaperId = rollingPaperId,
            anonymous = request.anonymous,
            authorName = request.authorName,
            content = request.content,
            colorCode = request.colorCode,
            displayStyle = request.displayStyle,
            textSize = request.textSize,
            positionX = request.positionX,
            positionY = request.positionY,
            width = request.width,
            height = request.height,
            rotation = request.rotation
        )
        val postItId = rollingPaperPostItFacade.createRollingPaperPostIt(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = RollingPaperPostItCreateResponse.from(postItId = postItId)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PostMapping(path = ["/shared/{shareToken}/post-its"])
    fun createSharedRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "shareToken") shareToken: String,
        @RequestBody request: RollingPaperPostItCreateRequest
    ): ApiResponse<RollingPaperPostItCreateResponse> {
        validator.validateSharedRollingPaperPostItCreateRequest(
            shareToken = shareToken,
            request = request
        )
        val command = RollingPaperSharedPostItCreateCommand(
            shareToken = shareToken,
            anonymous = request.anonymous,
            authorName = request.authorName,
            content = request.content,
            colorCode = request.colorCode,
            displayStyle = request.displayStyle,
            textSize = request.textSize,
            positionX = request.positionX,
            positionY = request.positionY,
            width = request.width,
            height = request.height,
            rotation = request.rotation
        )
        val postItId = rollingPaperPostItFacade.createSharedRollingPaperPostIt(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = RollingPaperPostItCreateResponse.from(postItId = postItId)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PutMapping(path = ["/post-its/{postItId}"])
    fun updateRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "postItId") postItId: String,
        @RequestBody request: RollingPaperPostItUpdateRequest
    ): ApiResponse<Unit> {
        validator.validateRollingPaperPostItUpdateRequest(
            postItId = postItId,
            request = request
        )
        val command = RollingPaperPostItUpdateCommand(
            postItId = postItId,
            content = request.content,
            colorCode = request.colorCode,
            displayStyle = request.displayStyle,
            textSize = request.textSize,
            width = request.width,
            height = request.height
        )
        rollingPaperPostItCommandService.updateRollingPaperPostIt(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PutMapping(path = ["/post-its/{postItId}/layout"])
    fun updateRollingPaperPostItLayout(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "postItId") postItId: String,
        @RequestBody request: RollingPaperPostItLayoutUpdateRequest
    ): ApiResponse<Unit> {
        validator.validateRollingPaperPostItLayoutUpdateRequest(
            postItId = postItId,
            request = request
        )
        val command = RollingPaperPostItLayoutUpdateCommand(
            postItId = postItId,
            positionX = request.positionX!!,
            positionY = request.positionY!!,
            rotation = request.rotation!!
        )
        rollingPaperPostItCommandService.updateRollingPaperPostItLayout(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/post-its/{postItId}"])
    fun deleteRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "postItId") postItId: String
    ): ApiResponse<Unit> {
        validator.validatePostItId(postItId = postItId)
        val command = RollingPaperPostItDeleteCommand(
            postItId = postItId,
            deletedAt = Instant.now()
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/post-its/{postItId}/restore"])
    fun restoreRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "postItId") postItId: String
    ): ApiResponse<Unit> {
        validator.validatePostItId(postItId = postItId)
        val command = RollingPaperPostItRestoreCommand(
            postItId = postItId,
            restoredAt = Instant.now()
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/post-its/{postItId}/reports"])
    fun reportRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "postItId") postItId: String,
        @RequestBody request: RollingPaperPostItReportRequest
    ): ApiResponse<Unit> {
        validator.validateRollingPaperPostItReportRequest(
            postItId = postItId,
            request = request
        )
        val command = RollingPaperPostItReportCommand(
            postItId = postItId,
            reasonCode = request.reasonCode,
            detail = request.detail
        )
        rollingPaperPostItCommandService.reportRollingPaperPostIt(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = CREATED)
    }
}
