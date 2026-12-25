package com.thanksletter.app.core.inquiry.presentation

import com.thanksletter.app.core.image.presentation.PhotoFileIdsValidator
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryPhotoUploadCommand
import com.thanksletter.app.core.inquiry.application.dto.command.InquiryRegisterCommand
import com.thanksletter.app.core.inquiry.presentation.request.InquiryPhotoUploadsRequest
import com.thanksletter.app.core.inquiry.presentation.request.InquiryRegisterRequest
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.MAX_COUNT
import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.BAD_REQUEST
import com.thanksletter.modules.api.exception.CommonException
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity.Companion.CONTENT_MAX_LENGTH
import com.thanksletter.storage.rdb.core.inquiry.entity.InquiryJpaEntity.Companion.TITLE_MAX_LENGTH
import org.springframework.stereotype.Component

@Component
class InquiryClientValidator {

    companion object {
        const val CONTENT_MIN_LENGTH = 10
        const val TYPE_EMPTY_MESSAGE = "문의 유형을 선택해 주세요."
        const val TITLE_EMPTY_MESSAGE = "문의 제목을 입력해 주세요."
        const val TITLE_TOO_LONG_MESSAGE = "문의 제목은 ${TITLE_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val CONTENT_LENGTH_MESSAGE = "문의 내용은 ${CONTENT_MIN_LENGTH}자에서 ${CONTENT_MAX_LENGTH}자까지 입력할 수 있습니다."
        const val FILE_IDS_TOO_MANY_MESSAGE = "사진은 ${MAX_COUNT}장까지 첨부할 수 있습니다."
        const val PHOTOS_SIZE_MESSAGE = "사진은 한 번에 1장에서 ${MAX_COUNT}장까지 올릴 수 있습니다."
        const val PHOTO_CONTENT_TYPE_MESSAGE = "JPEG, PNG, WebP 사진만 올릴 수 있습니다."
        const val PHOTO_FILE_SIZE_MESSAGE = "사진은 한 장에 10MB까지 올릴 수 있습니다."
        const val INQUIRY_SEQ_INVALID_MESSAGE = "문의가 올바르지 않습니다."
    }

    fun validateInquiryRegisterRequest(request: InquiryRegisterRequest): InquiryRegisterCommand {
        val type = request.type
        if (type == null) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = TYPE_EMPTY_MESSAGE
            )
        }
        val title = request.title?.trim()
        if (title.isNullOrEmpty()) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = TITLE_EMPTY_MESSAGE
            )
        }
        if (TITLE_MAX_LENGTH < title.codePointCount(0, title.length)) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = TITLE_TOO_LONG_MESSAGE
            )
        }
        val content = request.content?.trim().orEmpty()
        val contentLength = content.codePointCount(0, content.length)
        if (contentLength < CONTENT_MIN_LENGTH || CONTENT_MAX_LENGTH < contentLength) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = CONTENT_LENGTH_MESSAGE
            )
        }
        val fileIds = PhotoFileIdsValidator.validateFileIds(
            fileIds = request.fileIds,
            maxCount = MAX_COUNT,
            tooManyMessage = FILE_IDS_TOO_MANY_MESSAGE
        )
        return InquiryRegisterCommand(
            type = type,
            title = title,
            content = content,
            fileIds = fileIds
        )
    }

    fun validateInquirySeq(inquirySeq: Long) {
        if (inquirySeq <= 0) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = INQUIRY_SEQ_INVALID_MESSAGE
            )
        }
    }

    fun validateInquiryPhotoUploadsRequest(request: InquiryPhotoUploadsRequest): List<InquiryPhotoUploadCommand> {
        val photos = request.photos
        if (photos.isNullOrEmpty() || MAX_COUNT < photos.size) {
            throw CommonException.of(
                codeAndMessage = BAD_REQUEST,
                detailMessage = PHOTOS_SIZE_MESSAGE
            )
        }
        return photos.map {
            val contentType = it.contentType
            if (contentType == null || !InquiryPhotoPolicy.isAllowedContentType(contentType = contentType)) {
                throw CommonException.of(
                    codeAndMessage = BAD_REQUEST,
                    detailMessage = PHOTO_CONTENT_TYPE_MESSAGE
                )
            }
            val fileSize = it.fileSize
            if (fileSize == null || !InquiryPhotoPolicy.isAllowedFileSize(fileSize = fileSize)) {
                throw CommonException.of(
                    codeAndMessage = BAD_REQUEST,
                    detailMessage = PHOTO_FILE_SIZE_MESSAGE
                )
            }
            InquiryPhotoUploadCommand(
                contentType = contentType,
                fileSize = fileSize
            )
        }
    }
}
