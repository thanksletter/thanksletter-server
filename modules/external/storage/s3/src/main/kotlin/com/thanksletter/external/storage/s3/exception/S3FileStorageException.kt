package com.thanksletter.external.storage.s3.exception

class S3FileStorageException(
    override val message: String,
    cause: Throwable?
) : RuntimeException(
    message,
    cause
)
