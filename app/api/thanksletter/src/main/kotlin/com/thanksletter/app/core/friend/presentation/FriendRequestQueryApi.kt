package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.FriendRequestQueryUseCase
import com.thanksletter.app.core.friend.persistence.dto.FriendRequestSummaryDto
import com.thanksletter.app.core.friend.presentation.response.FriendRequestSummaryResponse
import com.thanksletter.app.core.user.facade.UserProfileImageFacade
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
    private val userProfileImageFacade: UserProfileImageFacade
) {

    @GetMapping(path = ["/received"])
    fun findReceivedFriendRequestSummariesByCursor(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @CursorPageable cursor: Cursor
    ): ApiResponse<List<FriendRequestSummaryResponse>> {
        val friendRequestSummaries = friendRequestQueryService.findReceivedFriendRequestSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = createFriendRequestSummaryResponses(friendRequestSummaries = friendRequestSummaries)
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
        val friendRequestSummaries = friendRequestQueryService.findSentFriendRequestSummariesByCursor(
            tlUser = thanksLetterUser,
            cursor = cursor
        )
        val payload = createFriendRequestSummaryResponses(friendRequestSummaries = friendRequestSummaries)
        return ApiResponse.of(
            codeAndMessage = OK,
            data = payload
        )
    }

    private fun createFriendRequestSummaryResponses(friendRequestSummaries: List<FriendRequestSummaryDto>): List<FriendRequestSummaryResponse> {
        val profileImageUrls = userProfileImageFacade.findProfileImageUrlsByUserSeqs(
            userSeqs = friendRequestSummaries.map { it.userSeq }
        )
        return friendRequestSummaries.map {
            FriendRequestSummaryResponse.of(
                friendRequest = it,
                profileImageUrl = profileImageUrls[it.userSeq]
            )
        }
    }
}
