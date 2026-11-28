package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.presentation.response.FriendRequestSummaryResponse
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
@RequestMapping(path = ["/api/friends/requests"])
class FriendRequestQueryApi(
    private val friendRequestQueryService: FriendRequestQueryUseCase,
    private val validator: FriendClientValidator
) {

    @GetMapping(path = ["/received"])
    fun findReceivedFriendRequestSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<FriendRequestSummaryResponse>> {
        validator.validateFriendRequestSummariesRequest(cursor = cursor)
        val friendRequestSummaries = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = friendRequestSummaries.map { FriendRequestSummaryResponse.from(friendRequest = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    @GetMapping(path = ["/sent"])
    fun findSentFriendRequestSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<FriendRequestSummaryResponse>> {
        validator.validateFriendRequestSummariesRequest(cursor = cursor)
        val friendRequestSummaries = friendRequestQueryService.findSentFriendRequestSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = friendRequestSummaries.map { FriendRequestSummaryResponse.from(friendRequest = it) }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
