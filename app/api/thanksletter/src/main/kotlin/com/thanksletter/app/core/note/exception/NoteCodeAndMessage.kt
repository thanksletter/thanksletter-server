package com.thanksletter.app.core.note.exception

import com.thanksletter.domain.note.NoteSendPolicy.SEND_LIMIT
import com.thanksletter.domain.note.NoteSendPolicy.SEND_LIMIT_PERIOD
import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class NoteCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    NOTE_ALREADY_SENT(
        code = 409,
        message = "이미 보낸 쪽지입니다."
    ),
    NOTE_NOT_FOUND(
        code = 404,
        message = "쪽지를 찾을 수 없습니다."
    ),
    NOTE_DRAFT_NOT_FOUND(
        code = 404,
        message = "임시 저장한 쪽지를 찾을 수 없습니다."
    ),
    NOTE_ALREADY_REPORTED(
        code = 409,
        message = "이미 신고한 쪽지입니다."
    ),
    NOTE_DRAFT_LIMIT_EXCEEDED(
        code = 409,
        message = "임시 저장은 20개까지 할 수 있습니다."
    ),
    NOTE_SEND_LIMIT_EXCEEDED(
        code = 429,
        message = "쪽지는 ${SEND_LIMIT_PERIOD.toMinutes()}분에 ${SEND_LIMIT}건까지 보낼 수 있습니다. 잠시 후 다시 시도해 주세요."
    )
}
