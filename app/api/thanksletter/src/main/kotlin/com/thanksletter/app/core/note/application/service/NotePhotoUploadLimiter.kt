package com.thanksletter.app.core.note.application.service

import com.thanksletter.app.core.image.exception.ImageCodeAndMessage.IMAGE_UPLOAD_LIMIT_EXCEEDED
import com.thanksletter.app.core.image.exception.ImageTypeException
import com.thanksletter.domain.note.NotePhotoPolicy.UPLOAD_LIMIT
import com.thanksletter.domain.note.NotePhotoPolicy.UPLOAD_LIMIT_PERIOD
import com.thanksletter.storage.memory.core.quota.RequestQuotaRepository
import org.springframework.stereotype.Component

@Component
class NotePhotoUploadLimiter(
    private val requestQuotaRepository: RequestQuotaRepository
) {

    companion object {
        private const val QUOTA_NAME = "image-upload"
    }

    fun checkAndConsume(
        userSeq: Long,
        count: Int
    ) {
        val allowed = requestQuotaRepository.tryConsume(
            name = QUOTA_NAME,
            userSeq = userSeq,
            count = count,
            limit = UPLOAD_LIMIT,
            period = UPLOAD_LIMIT_PERIOD
        )
        if (!allowed) {
            throw ImageTypeException.from(codeAndMessage = IMAGE_UPLOAD_LIMIT_EXCEEDED)
        }
    }
}
