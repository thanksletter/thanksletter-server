package com.thanksletter.app.core.friend.presentation

import com.thanksletter.app.core.friend.facade.FriendFacade
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.NO_CONTENT
import com.thanksletter.modules.api.response.ApiResponse
import com.thanksletter.modules.auth.LoginOnly
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping(path = ["/api/friends"])
class FriendCommandApi(
    private val friendFacade: FriendFacade,
    private val validator: FriendClientValidator
) {

    @DeleteMapping(path = ["/{friendUserSeq}"])
    fun deleteFriendByFriendUserSeq(
        @LoginOnly thanksLetterUser: ThanksLetterUser,
        @PathVariable(name = "friendUserSeq") friendUserSeq: Long
    ): ApiResponse<Unit> {
        validator.validateFriendUserSeq(friendUserSeq = friendUserSeq)
        friendFacade.deleteFriendByFriendUserSeq(
            tlUser = thanksLetterUser,
            friendUserSeq = friendUserSeq
        )
        return ApiResponse.from(codeAndMessage = NO_CONTENT)
    }
}
