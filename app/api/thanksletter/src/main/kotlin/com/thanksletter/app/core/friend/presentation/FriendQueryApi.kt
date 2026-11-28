package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.presentation.response.FriendSummariesResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/friends"])
class FriendQueryApi(
    private val friendQueryService: FriendQueryUseCase,
    private val validator: FriendClientValidator
) {

    @GetMapping
    fun findFriendSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestParam(name = "cursor", required = false) cursor: Long?,
        @RequestParam(name = "size", defaultValue = "20") size: Int
    ): ApiResponse<FriendSummariesResponse> {
        validator.validateFriendSummariesRequest(
            cursor = cursor,
            size = size
        )
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor,
            size = size
        )
        val payload = FriendSummariesResponse.from(friendSummaries = friendSummaries)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
