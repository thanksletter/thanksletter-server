package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_INVITATION_NOT_FOUND

internal class FriendInvitationNotFoundException(
    detailMessage: String?,
    cause: Throwable?
) : FriendTypeException(
    codeAndMessage = FRIEND_INVITATION_NOT_FOUND,
    detailMessage = detailMessage,
    cause = cause
)
