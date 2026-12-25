package com.thanksletter.app.core.guestnote.presentation

import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteAcceptRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteOpenRequest
import com.thanksletter.app.core.guestnote.presentation.request.GuestNoteSendRequest
import com.thanksletter.app.core.image.presentation.PhotoFileIdsValidator
import com.thanksletter.app.core.note.presentation.NoteClientValidator
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.LINK_TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.SIGNATURE_MAX_LENGTH
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class GuestNoteClientValidator(
    private val noteClientValidator: NoteClientValidator
) {

    companion object {
        const val CONTENT_EMPTY_MESSAGE = "쪽지 본문을 입력해 주세요."
        const val CONTENT_TOO_LONG_MESSAGE = "쪽지 본문은 ${CONTENT_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val SIGNATURE_EMPTY_MESSAGE = "서명을 입력해 주세요."
        const val SIGNATURE_TOO_LONG_MESSAGE = "서명은 ${SIGNATURE_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val PASSWORD_MIN_LENGTH = 4
        const val PASSWORD_MAX_LENGTH = 20
        const val PASSWORD_EMPTY_MESSAGE = "비밀번호를 입력해 주세요."
        const val PASSWORD_LENGTH_MESSAGE = "비밀번호는 ${PASSWORD_MIN_LENGTH}자 이상 ${PASSWORD_MAX_LENGTH}자 이하로 입력해 주세요."
        const val PASSWORD_WHITESPACE_MESSAGE = "비밀번호에는 공백을 사용할 수 없습니다."
        const val LINK_TOKEN_INVALID_MESSAGE = "열람 링크가 올바르지 않습니다."
        const val GUEST_NOTE_SEQ_INVALID_MESSAGE = "쪽지가 올바르지 않습니다."
        private val LINK_TOKEN_PATTERN = Regex(pattern = "^[A-Za-z0-9]{$LINK_TOKEN_LENGTH}$")
    }

    fun validateGuestNoteSendRequest(
        request: GuestNoteSendRequest,
        sentAt: Instant
    ): GuestNoteSendCommand {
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
        val password = request.password?.let { validatePassword(password = it) }
        val fileIds = PhotoFileIdsValidator.validateFileIds(fileIds = request.fileIds)
        return GuestNoteSendCommand(
            content = content,
            signature = signature,
            password = password,
            fileIds = fileIds,
            sentAt = sentAt,
            draftId = request.draftId?.let { noteClientValidator.validateNoteDraftId(draftId = it) }
        )
    }

    fun validateGuestNoteOpenRequest(
        linkToken: String,
        request: GuestNoteOpenRequest,
        openedAt: Instant
    ): GuestNoteOpenCommand {
        validateLinkToken(linkToken = linkToken)
        val password = request.password?.let { validatePassword(password = it) }
        return GuestNoteOpenCommand(
            linkToken = linkToken,
            password = password,
            openedAt = openedAt
        )
    }

    fun validateGuestNoteAcceptRequest(
        linkToken: String,
        request: GuestNoteAcceptRequest,
        acceptedAt: Instant
    ): GuestNoteAcceptCommand {
        validateLinkToken(linkToken = linkToken)
        val password = request.password?.let { validatePassword(password = it) }
        return GuestNoteAcceptCommand(
            linkToken = linkToken,
            password = password,
            acceptedAt = acceptedAt
        )
    }

    fun validateLinkToken(linkToken: String) {
        if (!LINK_TOKEN_PATTERN.matches(input = linkToken)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = LINK_TOKEN_INVALID_MESSAGE
            )
        }
    }

    fun validateGuestNoteSeq(guestNoteSeq: Long) {
        if (guestNoteSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = GUEST_NOTE_SEQ_INVALID_MESSAGE
            )
        }
    }

    private fun validatePassword(password: String): String {
        if (password.isEmpty()) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = PASSWORD_EMPTY_MESSAGE
            )
        }
        if (password.any { it.isWhitespace() }) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = PASSWORD_WHITESPACE_MESSAGE
            )
        }
        val passwordLength = password.codePointCount(0, password.length)
        if (passwordLength < PASSWORD_MIN_LENGTH || PASSWORD_MAX_LENGTH < passwordLength) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = PASSWORD_LENGTH_MESSAGE
            )
        }
        return password
    }
}
