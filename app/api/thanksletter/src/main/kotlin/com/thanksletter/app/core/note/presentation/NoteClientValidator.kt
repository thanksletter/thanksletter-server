package com.thanksletter.app.core.note.presentation

import com.thanksletter.app.core.note.application.command.NoteSendCommand
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.SIGNATURE_MAX_LENGTH
import org.springframework.stereotype.Component

@Component
class NoteClientValidator {

    fun validateNoteSendRequest(request: NoteSendRequest): NoteSendCommand {
        val recipientUserSeq = request.recipientUserSeq
        if (recipientUserSeq == null || recipientUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "쪽지를 받을 사용자가 올바르지 않습니다."
            )
        }
        val content = request.content
        if (content == null || content.isBlank() || CONTENT_MAX_LENGTH < content.codePointCount(0, content.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "쪽지 본문은 1자에서 ${CONTENT_MAX_LENGTH}자까지 입력할 수 있습니다."
            )
        }
        val signature = request.signature?.trim()
        if (signature.isNullOrEmpty() || SIGNATURE_MAX_LENGTH < signature.codePointCount(0, signature.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "서명은 1자에서 ${SIGNATURE_MAX_LENGTH}자까지 입력할 수 있습니다."
            )
        }
        return NoteSendCommand(
            recipientUserSeq = recipientUserSeq,
            content = content,
            signature = signature
        )
    }
}
