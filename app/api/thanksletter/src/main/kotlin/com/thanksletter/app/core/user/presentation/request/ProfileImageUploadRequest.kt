package com.thanksletter.app.core.user.presentation.request

data class ProfileImageUploadRequest(
    val contentType: String?,
    val fileSize: Long?
)
