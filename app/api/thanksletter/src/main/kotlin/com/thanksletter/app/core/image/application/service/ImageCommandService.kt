package com.thanksletter.app.core.image.application.service

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.command.ImageAttachCommand
import com.thanksletter.app.core.image.application.command.ImageUploadCreateCommand
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_ALREADY_USED
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.entity.ImageJpaEntity
import com.thanksletter.storage.rdb.core.image.entity.ImageUploadJpaEntity
import com.thanksletter.storage.rdb.core.image.repository.ImageCommandRepository
import com.thanksletter.storage.rdb.core.image.repository.ImageQueryRepository
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadCommandRepository
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ImageCommandService(
    private val imageCommandRepository: ImageCommandRepository,
    private val imageQueryRepository: ImageQueryRepository,
    private val imageUploadCommandRepository: ImageUploadCommandRepository,
    private val imageUploadQueryRepository: ImageUploadQueryRepository
) : ImageCommandUseCase {

    @Transactional
    override fun createImageUploads(
        userSeq: Long,
        commands: List<ImageUploadCreateCommand>
    ) {
        commands.forEach {
            imageUploadCommandRepository.save(
                imageUpload = ImageUploadJpaEntity(
                    userSeq = userSeq,
                    fileId = it.fileId,
                    objectKey = it.objectKey,
                    contentType = it.contentType,
                    fileSize = it.fileSize
                )
            )
        }
    }

    @Transactional
    override fun attachImages(
        userSeq: Long,
        command: ImageAttachCommand
    ) {
        val fileIds = command.fileIds
        if (fileIds.isEmpty()) {
            return
        }
        val uploads = imageUploadQueryRepository.findByUserSeqAndFileIdsForUpdate(
            userSeq = userSeq,
            fileIds = fileIds
        )
        if (uploads.size != fileIds.size) {
            throw ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_NOT_FOUND)
        }
        if (imageQueryRepository.existsByFileIdsForUpdate(fileIds = fileIds)) {
            throw ImageTypeException.from(codeAndMessage = IMAGE_ALREADY_USED)
        }
        val uploadsByFileId = uploads.associateBy { it.fileId }
        fileIds.forEachIndexed { index, fileId ->
            val upload = uploadsByFileId.getValue(fileId)
            imageCommandRepository.save(
                image = ImageJpaEntity(
                    imageType = command.imageType,
                    targetSeq = command.targetSeq,
                    sortOrder = index + 1,
                    objectKey = upload.objectKey,
                    fileId = upload.fileId,
                    contentType = upload.contentType,
                    fileSize = upload.fileSize
                )
            )
        }
    }

    @Transactional
    override fun deleteImagesByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ) {
        imageCommandRepository.deleteByImageTypeAndTargetSeq(
            imageType = imageType,
            targetSeq = targetSeq
        )
    }

    @Transactional
    override fun deleteImagesByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ) {
        imageCommandRepository.deleteByImageTypeAndTargetSeqs(
            imageType = imageType,
            targetSeqs = targetSeqs
        )
    }

    @Transactional
    override fun deleteImageUploadsBySeqs(imageUploadSeqs: List<Long>) {
        imageUploadCommandRepository.deleteBySeqs(imageUploadSeqs = imageUploadSeqs)
    }
}
