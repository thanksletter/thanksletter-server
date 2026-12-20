package com.thanksletter.app.core.user.application.command

data class ProfileImageUploadCommand(
    val contentType: String,
    val fileSize: Long
)
