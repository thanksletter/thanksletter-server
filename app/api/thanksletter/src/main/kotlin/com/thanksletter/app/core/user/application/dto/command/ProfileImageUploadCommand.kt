package com.thanksletter.app.core.user.application.dto.command

data class ProfileImageUploadCommand(
    val contentType: String,
    val fileSize: Long
)
