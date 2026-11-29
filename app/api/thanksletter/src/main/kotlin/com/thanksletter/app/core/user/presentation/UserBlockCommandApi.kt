package com.thanksletter.app.core.user.presentation

import com.thanksletter.app.core.user.application.command.UserBlockCreateCommand
import com.thanksletter.app.core.user.facade.UserBlockFacade
import com.thanksletter.app.core.user.presentation.request.UserBlockCreateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/users/blocks"])
class UserBlockCommandApi(
    private val userBlockFacade: UserBlockFacade,
    private val validator: UserClientValidator
) {

    @PostMapping
    fun blockUser(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: UserBlockCreateRequest
    ): ApiResponse<Unit> {
        validator.validateUserBlockCreateRequest(request = request)
        val command = UserBlockCreateCommand(
            blockedUserSeq = request.blockedUserSeq!!,
            blockedAt = Instant.now()
        )
        userBlockFacade.blockUser(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/{blockedUserSeq}"])
    fun unblockUserByBlockedUserSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "blockedUserSeq") blockedUserSeq: Long
    ): ApiResponse<Unit> {
        validator.validateBlockedUserSeq(blockedUserSeq = blockedUserSeq)
        userBlockFacade.unblockUserByBlockedUserSeq(
            tlUser = thanksLetterUser,
            blockedUserSeq = blockedUserSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
