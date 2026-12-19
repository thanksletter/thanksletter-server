package com.thanksletter.app.core.guestnote.exception

import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.LOCK_DURATION
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class GuestNoteCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    GUEST_NOTE_PASSWORD_MISMATCH(
        code = 403,
        message = "비밀번호가 올바르지 않습니다."
    ),
    GUEST_NOTE_SENDER_SELF(
        code = 403,
        message = "내가 보낸 쪽지에는 답장할 수 없습니다."
    ),
    GUEST_NOTE_NOT_FOUND(
        code = 404,
        message = "쪽지를 찾을 수 없습니다."
    ),
    GUEST_NOTE_ALREADY_ACCEPTED(
        code = 409,
        message = "이미 다른 사용자가 받은 쪽지입니다."
    ),
    GUEST_NOTE_EXPIRED(
        code = 410,
        message = "열람 기간이 지난 쪽지입니다."
    ),
    GUEST_NOTE_LOCKED(
        code = 429,
        message = "비밀번호를 ${MAX_FAILED_ATTEMPTS}번 틀려 ${LOCK_DURATION.toMinutes()}분 동안 열람할 수 없습니다."
    )
}
