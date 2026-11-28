package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.command.FriendRequestCreateCommand
import com.thanksletter.app.core.friend.facade.FriendRequestFacade
import com.thanksletter.app.core.friend.presentation.request.FriendRequestCreateRequest
import com.thanksletter.app.core.friend.presentation.response.FriendRequestCreateResponse
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.CREATED
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/friends"])
class FriendRequestCommandApi(
    private val friendRequestFacade: FriendRequestFacade,
    private val validator: FriendClientValidator
) {

    @PostMapping(path = ["/requests"])
    fun createFriendRequest(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @RequestBody request: FriendRequestCreateRequest
    ): ApiResponse<FriendRequestCreateResponse> {
        validator.validateFriendRequestCreateRequest(request = request)
        val command = FriendRequestCreateCommand(
            receiverUserSeq = request.receiverUserSeq!!,
            requestedAt = Instant.now()
        )
        val result = friendRequestFacade.createFriendRequest(
            tlUser = thanksLetterUser,
            command = command
        )
        val payload = FriendRequestCreateResponse.from(result = result)
        return ApiResponse.of(
            codeAndMessage = CREATED,
            data = payload
        )
    }

    @PostMapping(path = ["/requests/{friendRequestSeq}/accept"])
    fun acceptFriendRequest(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "friendRequestSeq") friendRequestSeq: Long
    ): ApiResponse<Unit> {
        validator.validateFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        friendRequestFacade.acceptFriendRequest(
            tlUser = thanksLetterUser,
            friendRequestSeq = friendRequestSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @PostMapping(path = ["/requests/{friendRequestSeq}/decline"])
    fun declineFriendRequest(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "friendRequestSeq") friendRequestSeq: Long
    ): ApiResponse<Unit> {
        validator.validateFriendRequestSeq(friendRequestSeq = friendRequestSeq)
        friendRequestFacade.declineFriendRequest(
            tlUser = thanksLetterUser,
            friendRequestSeq = friendRequestSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
