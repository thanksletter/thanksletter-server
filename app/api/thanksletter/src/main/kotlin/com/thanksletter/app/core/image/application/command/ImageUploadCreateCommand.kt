package com.thanksletter.app.core.image.application.command

data class ImageUploadCreateCommand(
    val fileId: String,
    val objectKey: String,
    val contentType: String,
    val fileSize: Long
)
