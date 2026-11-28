package com.thanksletter.app.core.friend.exception

import com.thanksletter.app.core.friend.exception.FriendCodeAndMessage.FRIEND_RE_REQUEST_WAITING

internal class FriendReRequestWaitingException(
    detailMessage: String?,
    cause: Throwable?
) : FriendTypeException(
    codeAndMessage = FRIEND_RE_REQUEST_WAITING,
    detailMessage = detailMessage,
    cause = cause
)
