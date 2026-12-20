package com.thanksletter.app.core.user.facade

import com.thanksletter.app.core.image.application.FileIdGenerator
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.command.ImageUploadCreateCommand
import com.thanksletter.app.core.image.application.dto.ImageUploadDto
import com.thanksletter.app.core.note.application.service.NotePhotoUploadLimiter
import com.thanksletter.app.core.user.application.UserCommandUseCase
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.app.core.user.application.command.ProfileImageUpdateCommand
import com.thanksletter.app.core.user.application.command.ProfileImageUploadCommand
import com.thanksletter.app.core.user.application.dto.ProfileImageUploadDto
import com.thanksletter.app.core.user.application.dto.UserProfileDto
import com.thanksletter.domain.image.ImageType.USER_PROFILE
import com.thanksletter.domain.user.ProfileImagePolicy
import com.thanksletter.domain.user.ProfileImagePolicy.UPLOAD_URL_EXPIRATION
import com.thanksletter.domain.user.ProfileImagePolicy.VIEW_URL_EXPIRATION
import com.thanksletter.modules.auth.user.ThanksLetterUser
import java.time.Instant
import org.springframework.stereotype.Component

@Component
class UserProfileImageFacade(
    private val userCommandService: UserCommandUseCase,
    private val userQueryService: UserQueryUseCase,
    private val imageCommandService: ImageCommandUseCase,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase,
    private val notePhotoUploadLimiter: NotePhotoUploadLimiter
) {

    companion object {
        private const val UPLOAD_COUNT = 1
    }

    fun issueProfileImageUpload(
        tlUser: ThanksLetterUser,
        command: ProfileImageUploadCommand,
        issuedAt: Instant
    ): ProfileImageUploadDto {
        notePhotoUploadLimiter.checkAndConsume(
            userSeq = tlUser.userSeq,
            count = UPLOAD_COUNT
        )
        val fileId = FileIdGenerator.generate(createdAt = issuedAt)
        val upload = ImageUploadDto(
            fileId = fileId,
            objectKey = ProfileImagePolicy.createObjectKey(
                fileId = fileId,
                contentType = command.contentType
            ),
            contentType = command.contentType,
            fileSize = command.fileSize
        )
        imageCommandService.createImageUploads(
            userSeq = tlUser.userSeq,
            commands = listOf(
                ImageUploadCreateCommand(
                    fileId = upload.fileId,
                    objectKey = upload.objectKey,
                    contentType = upload.contentType,
                    fileSize = upload.fileSize
                )
            )
        )
        val uploadUrl = imageFileStorageService.createUploadUrl(
            upload = upload,
            expiration = UPLOAD_URL_EXPIRATION
        )
        return ProfileImageUploadDto(
            fileId = upload.fileId,
            objectKey = upload.objectKey,
            uploadUrl = uploadUrl,
            expiresAt = issuedAt.plus(UPLOAD_URL_EXPIRATION)
        )
    }

    fun updateProfileImage(
        tlUser: ThanksLetterUser,
        command: ProfileImageUpdateCommand
    ) {
        val uploads = imageQueryService.findUploadsToValidate(
            userSeq = tlUser.userSeq,
            fileIds = listOf(command.fileId),
            reuseDraftPhotos = false
        )
        imageFileStorageService.validateUploaded(uploads = uploads)
        userCommandService.updateProfileImage(
            tlUser = tlUser,
            command = command
        )
    }

    fun findUserProfile(tlUser: ThanksLetterUser): UserProfileDto {
        val userProfile = userQueryService.findUserProfile(tlUser = tlUser)
        val image = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = USER_PROFILE,
            targetSeq = tlUser.userSeq
        ).firstOrNull() ?: return userProfile
        val profileImageUrl = imageFileStorageService.createViewUrl(
            objectKey = image.objectKey,
            expiration = VIEW_URL_EXPIRATION
        )
        return userProfile.copy(
            profileImageUrl = profileImageUrl,
            profileImageFileId = image.fileId
        )
    }

    fun findProfileImageUrlsByUserSeqs(userSeqs: List<Long>): Map<Long, String> {
        val socialProfileImageUrls = userQueryService.findSocialProfileImageUrlsByUserSeqs(userSeqs = userSeqs)
        val uploadedProfileImageUrls = imageQueryService.findImagesByImageTypeAndTargetSeqs(
            imageType = USER_PROFILE,
            targetSeqs = userSeqs
        ).mapValues { (_, images) ->
            imageFileStorageService.createViewUrl(
                objectKey = images.first().objectKey,
                expiration = VIEW_URL_EXPIRATION
            )
        }
        return socialProfileImageUrls + uploadedProfileImageUrls
    }
}
