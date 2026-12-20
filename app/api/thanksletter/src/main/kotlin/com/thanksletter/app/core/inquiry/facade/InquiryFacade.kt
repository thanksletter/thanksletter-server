package com.thanksletter.app.core.inquiry.facade

import com.thanksletter.app.core.image.application.FileIdGenerator
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.command.ImageUploadCreateCommand
import com.thanksletter.app.core.image.application.dto.ImageUploadDto
import com.thanksletter.app.core.inquiry.application.InquiryCommandUseCase
import com.thanksletter.app.core.inquiry.application.InquiryQueryUseCase
import com.thanksletter.app.core.inquiry.application.command.InquiryPhotoUploadCommand
import com.thanksletter.app.core.inquiry.application.command.InquiryRegisterCommand
import com.thanksletter.app.core.inquiry.application.dto.InquiryDetailResultDto
import com.thanksletter.app.core.inquiry.application.dto.InquiryPhotoDto
import com.thanksletter.app.core.inquiry.application.dto.InquiryPhotoUploadDto
import com.thanksletter.app.core.note.application.service.NotePhotoUploadLimiter
import com.thanksletter.domain.image.ImageType.INQUIRY
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.UPLOAD_URL_EXPIRATION
import com.thanksletter.domain.inquiry.InquiryPhotoPolicy.VIEW_URL_EXPIRATION
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class InquiryFacade(
    private val inquiryCommandService: InquiryCommandUseCase,
    private val inquiryQueryService: InquiryQueryUseCase,
    private val imageCommandService: ImageCommandUseCase,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase,
    private val notePhotoUploadLimiter: NotePhotoUploadLimiter
) {

    fun issueInquiryPhotoUploads(
        tlUser: ThanksLetterUser,
        commands: List<InquiryPhotoUploadCommand>,
        issuedAt: Instant
    ): List<InquiryPhotoUploadDto> {
        notePhotoUploadLimiter.checkAndConsume(
            userSeq = tlUser.userSeq,
            count = commands.size
        )
        val uploads = commands.map {
            val fileId = FileIdGenerator.generate(createdAt = issuedAt)
            ImageUploadDto(
                fileId = fileId,
                objectKey = InquiryPhotoPolicy.createObjectKey(
                    fileId = fileId,
                    contentType = it.contentType
                ),
                contentType = it.contentType,
                fileSize = it.fileSize
            )
        }
        imageCommandService.createImageUploads(
            userSeq = tlUser.userSeq,
            commands = uploads.map {
                ImageUploadCreateCommand(
                    fileId = it.fileId,
                    objectKey = it.objectKey,
                    contentType = it.contentType,
                    fileSize = it.fileSize
                )
            }
        )
        val expiresAt = issuedAt.plus(UPLOAD_URL_EXPIRATION)
        return uploads.map {
            val uploadUrl = imageFileStorageService.createUploadUrl(
                upload = it,
                expiration = UPLOAD_URL_EXPIRATION
            )
            InquiryPhotoUploadDto(
                fileId = it.fileId,
                objectKey = it.objectKey,
                uploadUrl = uploadUrl,
                expiresAt = expiresAt
            )
        }
    }

    fun registerInquiry(
        tlUser: ThanksLetterUser,
        command: InquiryRegisterCommand
    ): Long {
        validateUploaded(
            tlUser = tlUser,
            fileIds = command.fileIds
        )
        return inquiryCommandService.registerInquiry(
            tlUser = tlUser,
            command = command
        )
    }

    fun findInquiryDetail(
        tlUser: ThanksLetterUser,
        inquirySeq: Long
    ): InquiryDetailResultDto {
        val inquiry = inquiryQueryService.findInquiryDetailByInquirySeq(
            tlUser = tlUser,
            inquirySeq = inquirySeq
        )
        val photos = findPhotos(inquirySeq = inquirySeq)
        return InquiryDetailResultDto(
            inquiry = inquiry,
            photos = photos
        )
    }

    private fun validateUploaded(
        tlUser: ThanksLetterUser,
        fileIds: List<String>
    ) {
        if (fileIds.isEmpty()) {
            return
        }
        val uploads = imageQueryService.findUploadsToValidate(
            userSeq = tlUser.userSeq,
            fileIds = fileIds,
            reuseDraftPhotos = false
        )
        imageFileStorageService.validateUploaded(uploads = uploads)
    }

    private fun findPhotos(inquirySeq: Long): List<InquiryPhotoDto> {
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = INQUIRY,
            targetSeq = inquirySeq
        )
        return images.map {
            val url = imageFileStorageService.createViewUrl(
                objectKey = it.objectKey,
                expiration = VIEW_URL_EXPIRATION
            )
            InquiryPhotoDto(
                fileId = it.fileId,
                url = url
            )
        }
    }
}
