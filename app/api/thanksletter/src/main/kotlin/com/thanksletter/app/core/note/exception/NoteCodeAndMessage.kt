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
    )
}
