package com.thanksletter.app.core.image.application.service

import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.application.dto.ImageDto
import com.thanksletter.app.core.image.application.dto.ImageUploadDto
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_NOT_FOUND
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.domain.image.ImageType
import com.thanksletter.storage.rdb.core.image.repository.ImageQueryRepository
import com.thanksletter.storage.rdb.core.image.repository.ImageUploadQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ImageQueryService(
    private val imageQueryRepository: ImageQueryRepository,
    private val imageUploadQueryRepository: ImageUploadQueryRepository
) : ImageQueryUseCase {

    @Transactional(readOnly = true)
    override fun findUploadsToValidate(
        userSeq: Long,
        fileIds: List<String>,
        reuseDraftPhotos: Boolean
    ): List<ImageUploadDto> {
        val uploads = imageUploadQueryRepository.findByUserSeqAndFileIds(
            userSeq = userSeq,
            fileIds = fileIds
        )
        if (uploads.size != fileIds.size) {
            throw ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_NOT_FOUND)
        }
        val verifiedFileIds = if (reuseDraftPhotos) {
            imageQueryRepository.findFileIdsByImageTypeAndFileIds(
                imageType = ImageType.NOTE_DRAFT,
                fileIds = fileIds
            )
        } else {
            emptyList()
        }
        return uploads.filterNot { it.fileId in verifiedFileIds }
            .map { ImageUploadDto.from(upload = it) }
    }

    @Transactional(readOnly = true)
    override fun findImagesByImageTypeAndTargetSeq(
        imageType: ImageType,
        targetSeq: Long
    ): List<ImageDto> {
        val images = imageQueryRepository.findByImageTypeAndTargetSeq(
            imageType = imageType,
            targetSeq = targetSeq
        )
        return images.map { ImageDto.from(image = it) }
    }

    @Transactional(readOnly = true)
    override fun findImagesByImageTypeAndTargetSeqs(
        imageType: ImageType,
        targetSeqs: List<Long>
    ): Map<Long, List<ImageDto>> {
        val images = imageQueryRepository.findByImageTypeAndTargetSeqs(
            imageType = imageType,
            targetSeqs = targetSeqs
        )
        return images.groupBy(
            keySelector = { it.targetSeq },
            valueTransform = { ImageDto.from(image = it) }
        )
    }

    @Transactional(readOnly = true)
    override fun findUnattachedImageUploadSeqs(
        afterSeq: Long,
        createdBefore: Instant,
        size: Int
    ): List<Long> {
        return imageUploadQueryRepository.findUnattachedSeqsCreatedBefore(
            afterSeq = afterSeq,
            createdBefore = LocalDateTime.ofInstant(createdBefore, UTC),
            size = size
        )
    }
}
