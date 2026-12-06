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

    companion object {
        const val CONTENT_EMPTY_MESSAGE = "쪽지 본문을 입력해 주세요."
        const val CONTENT_TOO_LONG_MESSAGE = "쪽지 본문은 ${CONTENT_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val SIGNATURE_EMPTY_MESSAGE = "서명을 입력해 주세요."
        const val SIGNATURE_TOO_LONG_MESSAGE = "서명은 ${SIGNATURE_MAX_LENGTH}자까지 입력할 수 있습니다."
    }

    fun validateNoteSendRequest(request: NoteSendRequest): NoteSendCommand {
        val recipientUserSeq = request.recipientUserSeq
        if (recipientUserSeq == null || recipientUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "쪽지를 받을 사용자가 올바르지 않습니다."
            )
        }
        val content = request.content
        if (content == null || content.isBlank()) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = CONTENT_EMPTY_MESSAGE
            )
        }
        if (CONTENT_MAX_LENGTH < content.codePointCount(0, content.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = CONTENT_TOO_LONG_MESSAGE
            )
        }
        val signature = request.signature?.trim()
        if (signature.isNullOrEmpty()) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = SIGNATURE_EMPTY_MESSAGE
            )
        }
        if (SIGNATURE_MAX_LENGTH < signature.codePointCount(0, signature.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = SIGNATURE_TOO_LONG_MESSAGE
            )
        }
        return NoteSendCommand(
            recipientUserSeq = recipientUserSeq,
            content = content,
            signature = signature
        )
    }

    fun validateNoteSeq(noteSeq: Long) {
        if (noteSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "쪽지가 올바르지 않습니다."
            )
        }
    }
}
