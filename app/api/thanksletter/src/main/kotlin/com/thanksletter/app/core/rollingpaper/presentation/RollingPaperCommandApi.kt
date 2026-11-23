package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.facade.RollingPaperFacade
import com.thanksletter.app.core.rollingpaper.presentation.request.RollingPaperCreateRequest
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperCreateResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/rolling-papers"])
class RollingPaperCommandApi(
    private val rollingPaperFacade: RollingPaperFacade,
    private val validator: RollingPaperClientValidator
) {

    @PostMapping
    fun createRollingPaper(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: RollingPaperCreateRequest
    ): ApiResponse<RollingPaperCreateResponse> {
        validator.validateRollingPaperCreateRequest(request = request)
        val command = RollingPaperCreateCommand(
            userSeq = thanksLetterUser.userSeq,
            paperType = request.paperType,
            title = request.title,
            description = request.description,
            backgroundColor = request.backgroundColor,
            backgroundPattern = request.backgroundPattern,
            password = request.password
        )
        val rollingPaperId = rollingPaperFacade.createRollingPaper(command = command)
        val payload = RollingPaperCreateResponse.from(rollingPaperId = rollingPaperId)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }
}
