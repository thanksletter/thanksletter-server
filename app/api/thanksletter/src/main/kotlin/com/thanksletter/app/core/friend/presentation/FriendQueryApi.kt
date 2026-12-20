package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.FriendQueryUseCase
import com.thanksletter.app.core.friend.presentation.response.FriendSummaryResponse
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.paging.Cursor
import com.thanksletter.modules.api.paging.CursorPageable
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
    private val userProfileImageFacade: UserProfileImageFacade,
    private val validator: FriendClientValidator
) {

    @GetMapping
    fun findFriendSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestParam(name = "userSeq", required = false) userSeq: Long?,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<FriendSummaryResponse>> {
        validator.validateFriendSummariesRequest(userSeq = userSeq)
        val friendSummaries = if (userSeq == null) {
            friendQueryService.findFriendSummariesByCursor(
                tlUser = thanksLetterUser,
                cursor = cursor
            )
        } else {
            friendQueryService.findFriendSummariesByUserSeqAndCursor(
                tlUser = thanksLetterUser,
                userSeq = userSeq,
                cursor = cursor
            )
        }
        val profileImageUrls = userProfileImageFacade.findProfileImageUrlsByUserSeqs(
            userSeqs = friendSummaries.map { it.userSeq }
        )
        val payload = friendSummaries.map {
            FriendSummaryResponse.of(
                friend = it,
                profileImageUrl = profileImageUrls[it.userSeq]
            )
        }
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }
}
