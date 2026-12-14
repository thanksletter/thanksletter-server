package com.thanksletter.app.core.note.exception

import com.thanksletter.modules.api.codeandmessage.CodeAndMessage

enum class NoteCodeAndMessage(
    override val code: Int,
    override val message: String
) : CodeAndMessage {
    NOTE_NOT_FOUND(
        code = 404,
        message = "쪽지를 찾을 수 없습니다."
    )
}
