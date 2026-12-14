package com.thanksletter.external.storage.s3.exception

import com.thanksletter.external.storage.FileStorageException

class S3FileStorageException(
    override val message: String,
    cause: Throwable?
) : FileStorageException(
    message,
    cause
)
