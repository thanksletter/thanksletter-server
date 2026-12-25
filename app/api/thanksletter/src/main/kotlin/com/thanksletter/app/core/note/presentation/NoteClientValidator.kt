package com.thanksletter.app.core.note.presentation

import com.thanksletter.app.core.image.presentation.PhotoFileIdsValidator
import com.thanksletter.app.core.note.application.dto.command.NoteDraftSaveCommand
import com.thanksletter.app.core.note.application.dto.command.NotePermanentDeleteCommand
import com.thanksletter.app.core.note.application.dto.command.NotePhotoUploadCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRemoveCommand
import com.thanksletter.app.core.note.application.dto.command.NoteReportCommand
import com.thanksletter.app.core.note.application.dto.command.NoteRestoreCommand
import com.thanksletter.app.core.note.application.dto.command.NoteSendCommand
import com.thanksletter.app.core.note.presentation.request.NoteDraftSaveRequest
import com.thanksletter.app.core.note.presentation.request.NotePhotoUploadsRequest
import com.thanksletter.app.core.note.presentation.request.NoteReportRequest
import com.thanksletter.app.core.note.presentation.request.NoteSendRequest
import com.thanksletter.app.core.note.presentation.request.NoteSeqsRequest
import com.thanksletter.domain.note.NotePhotoPolicy
import com.thanksletter.domain.note.NotePhotoPolicy.MAX_COUNT
import com.thanksletter.domain.note.NoteReportReason.ETC
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.note.entity.NoteJpaEntity.Companion.SIGNATURE_MAX_LENGTH
import com.thanksletter.storage.rdb.core.note.entity.NoteReportJpaEntity.Companion.DETAIL_MAX_LENGTH
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class NoteClientValidator {

    companion object {
        const val CONTENT_EMPTY_MESSAGE = "쪽지 본문을 입력해 주세요."
        const val CONTENT_TOO_LONG_MESSAGE = "쪽지 본문은 ${CONTENT_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val SIGNATURE_EMPTY_MESSAGE = "서명을 입력해 주세요."
        const val SIGNATURE_TOO_LONG_MESSAGE = "서명은 ${SIGNATURE_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val INVALID_DRAFT_MESSAGE = "작성 중인 쪽지가 올바르지 않습니다."
        private val DRAFT_ID_PATTERN = Regex(pattern = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")
        const val NOTE_SEQS_MAX_SIZE = 50
        const val KEYWORD_MAX_LENGTH = 50
        const val KEYWORD_EMPTY_MESSAGE = "검색어를 입력해 주세요."
        const val KEYWORD_TOO_LONG_MESSAGE = "검색어는 ${KEYWORD_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val NOTE_SEQ_INVALID_MESSAGE = "쪽지가 올바르지 않습니다."
        const val NOTE_SEQS_SIZE_MESSAGE = "쪽지는 한 번에 1개에서 ${NOTE_SEQS_MAX_SIZE}개까지 선택할 수 있습니다."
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
        val fileIds = PhotoFileIdsValidator.validateFileIds(fileIds = request.fileIds)
        return NoteSendCommand(
            draftId = request.draftId?.let { validateNoteDraftId(draftId = it) },
            recipientUserSeq = recipientUserSeq,
            content = content,
            signature = signature,
            fileIds = fileIds
        )
    }

    fun validateNoteSeq(noteSeq: Long) {
        if (noteSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = NOTE_SEQ_INVALID_MESSAGE
            )
        }
    }

    fun validateNoteSearchKeyword(keyword: String?): String {
        val trimmedKeyword = keyword?.trim()
        if (trimmedKeyword.isNullOrEmpty()) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = KEYWORD_EMPTY_MESSAGE
            )
        }
        if (KEYWORD_MAX_LENGTH < trimmedKeyword.codePointCount(0, trimmedKeyword.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = KEYWORD_TOO_LONG_MESSAGE
            )
        }
        return trimmedKeyword
    }

    fun validateNoteRemoveRequest(
        request: NoteSeqsRequest,
        trashedAt: Instant
    ): NoteRemoveCommand {
        val noteSeqs = validateNoteSeqs(noteSeqs = request.noteSeqs)
        return NoteRemoveCommand(
            noteSeqs = noteSeqs,
            trashedAt = trashedAt
        )
    }

    fun validateNoteRestoreRequest(
        request: NoteSeqsRequest,
        restoredAt: Instant
    ): NoteRestoreCommand {
        val noteSeqs = validateNoteSeqs(noteSeqs = request.noteSeqs)
        return NoteRestoreCommand(
            noteSeqs = noteSeqs,
            restoredAt = restoredAt
        )
    }

    fun validateNotePermanentDeleteRequest(
        request: NoteSeqsRequest,
        deletedAt: Instant
    ): NotePermanentDeleteCommand {
        val noteSeqs = validateNoteSeqs(noteSeqs = request.noteSeqs)
        return NotePermanentDeleteCommand(
            noteSeqs = noteSeqs,
            deletedAt = deletedAt
        )
    }

    fun validateNoteDraftSaveRequest(
        request: NoteDraftSaveRequest,
        savedAt: Instant
    ): NoteDraftSaveCommand {
        val recipientUserSeq = request.recipientUserSeq
        if (recipientUserSeq != null && recipientUserSeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "쪽지를 받을 사용자가 올바르지 않습니다."
            )
        }
        val content = request.content.orEmpty()
        if (CONTENT_MAX_LENGTH < content.codePointCount(0, content.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = CONTENT_TOO_LONG_MESSAGE
            )
        }
        val signature = request.signature?.trim()?.ifEmpty { null }
        if (signature != null && SIGNATURE_MAX_LENGTH < signature.codePointCount(0, signature.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = SIGNATURE_TOO_LONG_MESSAGE
            )
        }
        val fileIds = PhotoFileIdsValidator.validateFileIds(fileIds = request.fileIds)
        return NoteDraftSaveCommand(
            draftId = validateNoteDraftId(draftId = request.draftId),
            recipientUserSeq = recipientUserSeq,
            content = content,
            signature = signature,
            fileIds = fileIds,
            savedAt = savedAt
        )
    }

    fun validateNoteDraftId(draftId: String?): String {
        val normalized = draftId?.lowercase()
        if (normalized == null || !DRAFT_ID_PATTERN.matches(input = normalized)) {
            throw CommonException.of(codeAndMessage = BAD_REQUEST, detailMessage = INVALID_DRAFT_MESSAGE)
        }
        return normalized
    }

    fun validateNoteReportRequest(
        noteSeq: Long,
        request: NoteReportRequest,
        reportedAt: Instant
    ): NoteReportCommand {
        validateNoteSeq(noteSeq = noteSeq)
        val reasonCode = request.reasonCode
        if (reasonCode == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "신고 사유를 선택해주세요."
            )
        }
        val detail = request.detail?.trim()?.ifEmpty { null }
        if (reasonCode == ETC && detail == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "기타 사유는 신고 내용을 입력해주세요."
            )
        }
        if (detail != null && DETAIL_MAX_LENGTH < detail.codePointCount(0, detail.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "신고 내용은 ${DETAIL_MAX_LENGTH}자까지 입력할 수 있습니다."
            )
        }
        return NoteReportCommand(
            noteSeq = noteSeq,
            reasonCode = reasonCode,
            detail = detail,
            reportedAt = reportedAt
        )
    }

    fun validateNotePhotoUploadsRequest(request: NotePhotoUploadsRequest): List<NotePhotoUploadCommand> {
        val photos = request.photos
        if (photos.isNullOrEmpty() || MAX_COUNT < photos.size) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = "사진은 한 번에 1장에서 ${MAX_COUNT}장까지 올릴 수 있습니다."
            )
        }
        return photos.map {
            val contentType = it.contentType
            if (contentType == null || !NotePhotoPolicy.isAllowedContentType(contentType = contentType)) {
                throw CommonException.of(
                    codeAndMessage = BAD_REQUEST,
                    detailMessage = "JPEG, PNG, WebP 사진만 올릴 수 있습니다."
                )
            }
            val fileSize = it.fileSize
            if (fileSize == null || !NotePhotoPolicy.isAllowedFileSize(fileSize = fileSize)) {
                throw CommonException.of(
                    codeAndMessage = BAD_REQUEST,
                    detailMessage = "사진은 한 장에 10MB까지 올릴 수 있습니다."
                )
            }
            NotePhotoUploadCommand(
                contentType = contentType,
                fileSize = fileSize
            )
        }
    }

    private fun validateNoteSeqs(noteSeqs: List<Long>?): List<Long> {
        val distinctNoteSeqs = noteSeqs?.distinct()
        if (distinctNoteSeqs.isNullOrEmpty() || NOTE_SEQS_MAX_SIZE < distinctNoteSeqs.size) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = NOTE_SEQS_SIZE_MESSAGE
            )
        }
        if (distinctNoteSeqs.any { it <= 0 }) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = NOTE_SEQ_INVALID_MESSAGE
            )
        }
        return distinctNoteSeqs
    }
}
