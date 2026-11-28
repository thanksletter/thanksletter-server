package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.presentation.response.FriendSummaryResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.api.response.CursorPagingResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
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
        @CursorPageable cursor: Cursor
    ): ApiResponse<CursorPagingResponse<FriendSummaryResponse>> {
        validator.validateFriendSummariesRequest(cursor = cursor)
        val friendSummaries = friendQueryService.findFriendSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = CursorPagingResponse.of(
            items = friendSummaries,
            cursor = cursor,
            indexOf = { it.friendSeq },
            mapper = { FriendSummaryResponse.from(friend = it) }
        )
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
