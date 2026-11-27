package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperPostItFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperPostItCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperPostItCreateResponse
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
import java.time.Instant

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
}
