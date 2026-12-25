package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.application.FriendCommandUseCase
import com.thanksletter.app.core.friend.application.dto.command.FriendDeleteCommand
import com.thanksletter.app.core.friend.presentation.request.FriendMemoUpdateRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/friends"])
class FriendCommandApi(
    private val friendCommandService: FriendCommandUseCase,
    private val validator: FriendClientValidator
) {

    @PutMapping(path = ["/{friendUserSeq}/memo"])
    fun updateFriendMemoByFriendUserSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "friendUserSeq") friendUserSeq: Long,
        @RequestBody request: FriendMemoUpdateRequest
    ): ApiResponse<Unit> {
        val command = validator.validateFriendMemoUpdateRequest(
            friendUserSeq = friendUserSeq,
            request = request
        )
        friendCommandService.updateFriendMemo(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/{friendUserSeq}"])
    fun deleteFriendByFriendUserSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "friendUserSeq") friendUserSeq: Long
    ): ApiResponse<Unit> {
        validator.validateFriendUserSeq(friendUserSeq = friendUserSeq)
        val command = FriendDeleteCommand(
            friendUserSeq = friendUserSeq,
            deletedAt = Instant.now()
        )
        friendCommandService.deleteFriend(
            tlUser = thanksLetterUser,
            command = command
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }

    @DeleteMapping(path = ["/{friendUserSeq}/memo"])
    fun deleteFriendMemoByFriendUserSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "friendUserSeq") friendUserSeq: Long
    ): ApiResponse<Unit> {
        validator.validateFriendUserSeq(friendUserSeq = friendUserSeq)
        friendCommandService.deleteFriendMemoByFriendUserSeq(
            tlUser = thanksLetterUser,
            friendUserSeq = friendUserSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
