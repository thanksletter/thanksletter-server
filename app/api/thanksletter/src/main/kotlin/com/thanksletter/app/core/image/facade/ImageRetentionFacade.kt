package com.thanksletter.app.core.image.facade

import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.FILE_STORAGE_UNAVAILABLE
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.domain.image.ImageUploadRetention
import com.thanksletter.modules.lock.DistributedLock
import java.time.Instant
import java.util.concurrent.TimeUnit.MINUTES
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation.NEVER
import org.springframework.transaction.annotation.Transactional

@Component
class ImageRetentionFacade(
    private val imageCommandService: ImageCommandUseCase,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase
) {

    companion object {
        private const val BATCH_SIZE = 500
    }

    // 선점 트랜잭션이 커밋된 다음에만 파일 저장소를 호출한다.
    @Transactional(propagation = NEVER)
    @DistributedLock(
        name = "image-retention",
        fixedKey = "all",
        leaseTime = 30,
        timeUnit = MINUTES
    )
    fun deleteUnattachedImages(now: Instant): Int {
        val createdBefore = ImageUploadRetention.calculateUnattachedExpiredBefore(now = now)
        var afterSeq = 0L
        var deletedCount = 0
        var failedCount = 0
        do {
            val candidates = imageQueryService.findUnattachedImageUploadSeqs(
                afterSeq = afterSeq,
                createdBefore = createdBefore,
                size = BATCH_SIZE
            )
            if (candidates.isEmpty()) {
                break
            }
            // 실패하거나 첨부된 건을 같은 실행에서 다시 선점하지 않는다.
            afterSeq = candidates.last()
            val uploads = imageCommandService.claimUnattachedImageUploads(imageUploadSeqs = candidates)
            if (uploads.isNotEmpty()) {
                val failedKeys = imageFileStorageService.deleteFiles(objectKeys = uploads.map { it.objectKey })
                failedCount += failedKeys.size
                val deletedSeqs = uploads.filterNot { it.objectKey in failedKeys }.map { it.imageUploadSeq }
                if (deletedSeqs.isNotEmpty()) {
                    deletedCount += imageCommandService.deleteImageUploadsBySeqs(imageUploadSeqs = deletedSeqs).toInt()
                }
            }
        } while (candidates.size == BATCH_SIZE)
        if (failedCount > 0) {
            throw ImageTypeException.of(
                codeAndMessage = FILE_STORAGE_UNAVAILABLE,
                detailMessage = "사진 ${failedCount}건 삭제에 실패했습니다. 다음 정리에서 재시도합니다.",
                cause = null
            )
        }
        return deletedCount
    }
}
