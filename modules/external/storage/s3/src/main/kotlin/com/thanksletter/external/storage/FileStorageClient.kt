package com.thanksletter.external.storage

import java.time.Duration

interface FileStorageClient {
    fun createUploadUrl(
        objectKey: String,
        contentType: String,
        contentLength: Long,
        expiration: Duration
    ): String

    fun createDownloadUrl(
        objectKey: String,
        expiration: Duration
    ): String

    fun findObjectSize(objectKey: String): Long?

    fun deleteObjects(objectKeys: List<String>): Set<String>
}
