package com.thanksletter.external.storage

open class FileStorageException(
    message: String,
    cause: Throwable?
) : RuntimeException(message, cause)
