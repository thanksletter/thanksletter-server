package com.thanksletter.domain.note

import com.thanksletter.domain.image.ImageFilePolicy
import java.time.Duration

object NotePhotoPolicy {

    const val MAX_COUNT = 3
    const val UPLOAD_LIMIT = 30
    val UPLOAD_LIMIT_PERIOD: Duration = Duration.ofMinutes(1)
    const val MAX_FILE_SIZE = ImageFilePolicy.MAX_FILE_SIZE
    val UPLOAD_URL_EXPIRATION: Duration = Duration.ofMinutes(5)
    val VIEW_URL_EXPIRATION: Duration = Duration.ofMinutes(10)
    private const val OBJECT_KEY_PREFIX = "notes/"

    fun isAllowedContentType(contentType: String): Boolean {
        return ImageFilePolicy.isAllowedContentType(contentType = contentType)
    }

    fun isAllowedFileSize(fileSize: Long): Boolean {
        return ImageFilePolicy.isAllowedFileSize(fileSize = fileSize)
    }

    fun createObjectKey(
        fileId: String,
        contentType: String
    ): String {
        return ImageFilePolicy.createObjectKey(
            prefix = OBJECT_KEY_PREFIX,
            fileId = fileId,
            contentType = contentType
        )
    }
}
