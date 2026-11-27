package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.presentation.response.RollingPaperDetailResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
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
    private val validator: RollingPaperClientValidator
) {

    @GetMapping(path = ["/{rollingPaperId}"])
    fun findRollingPaperDetailByRollingPaperId(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "rollingPaperId") rollingPaperId: String
    ): ApiResponse<RollingPaperDetailResponse> {
        validator.validateRollingPaperId(rollingPaperId = rollingPaperId)
        val rollingPaperDetail = rollingPaperQueryService.findRollingPaperDetailByRollingPaperIdAndUserSeq(
            rollingPaperId = rollingPaperId,
            userSeq = thanksLetterUser.userSeq
        )
        val payload = RollingPaperDetailResponse.from(rollingPaperDetail = rollingPaperDetail)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
