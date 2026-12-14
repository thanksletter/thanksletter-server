package com.thanksletter.domain.note

import java.time.Duration

object NotePhotoPolicy {

    const val MAX_COUNT = 3
    const val UPLOAD_LIMIT = 30
    val UPLOAD_LIMIT_PERIOD: Duration = Duration.ofMinutes(1)
    const val MAX_FILE_SIZE = 10L * 1_024 * 1_024
    val UPLOAD_URL_EXPIRATION: Duration = Duration.ofMinutes(5)
    val VIEW_URL_EXPIRATION: Duration = Duration.ofMinutes(10)
    private const val OBJECT_KEY_PREFIX = "notes/"
    private val EXTENSIONS_BY_CONTENT_TYPE = mapOf(
        "image/jpeg" to "jpg",
        "image/png" to "png",
        "image/webp" to "webp"
    )

    fun isAllowedContentType(contentType: String): Boolean {
        return EXTENSIONS_BY_CONTENT_TYPE.containsKey(contentType)
    }

    fun isAllowedFileSize(fileSize: Long): Boolean {
        return fileSize in 1..MAX_FILE_SIZE
    }

    fun createObjectKey(
        fileId: String,
        contentType: String
    ): String {
        val extension = EXTENSIONS_BY_CONTENT_TYPE.getValue(contentType)
        return "$OBJECT_KEY_PREFIX$fileId.$extension"
    }
}
