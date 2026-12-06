package com.thanksletter.app.core.note.exception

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
    NOTE_ALREADY_REPORTED(
        code = 409,
        message = "이미 신고한 쪽지입니다."
    )
}
