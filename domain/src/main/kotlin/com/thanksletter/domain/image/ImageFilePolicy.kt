package com.thanksletter.domain.image

object ImageFilePolicy {

    const val MAX_FILE_SIZE = 10L * 1_024 * 1_024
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
        prefix: String,
        fileId: String,
        contentType: String
    ): String {
        val extension = EXTENSIONS_BY_CONTENT_TYPE.getValue(contentType)
        return "$prefix$fileId.$extension"
    }
}
