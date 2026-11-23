package com.thanksletter.app.core.rollingpaper.presentation

import com.thanksletter.app.core.rollingpaper.application.RollingPaperPostItCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

@RestController
@RequestMapping(path = ["/api/rolling-papers"])
class RollingPaperPostItCommandApi(
    private val rollingPaperPostItCommandService: RollingPaperPostItCommandUseCase,
    private val validator: RollingPaperClientValidator
) {

    @DeleteMapping(path = ["/post-its/{postItId}"])
    fun deleteRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "postItId") postItId: String
    ): ApiResponse<Unit> {
        validator.validatePostItId(postItId = postItId)
        val command = RollingPaperPostItDeleteCommand(
            userSeq = thanksLetterUser.userSeq,
            postItId = postItId,
            deletedAt = Instant.now()
        )
        rollingPaperPostItCommandService.deleteRollingPaperPostIt(command = command)
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/post-its/{postItId}/restore"])
    fun restoreRollingPaperPostIt(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "postItId") postItId: String
    ): ApiResponse<Unit> {
        validator.validatePostItId(postItId = postItId)
        val command = RollingPaperPostItRestoreCommand(
            userSeq = thanksLetterUser.userSeq,
            postItId = postItId,
            restoredAt = Instant.now()
        )
        rollingPaperPostItCommandService.restoreRollingPaperPostIt(command = command)
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
