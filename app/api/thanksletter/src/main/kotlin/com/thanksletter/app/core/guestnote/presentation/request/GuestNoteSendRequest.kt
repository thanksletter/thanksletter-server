package com.thanksletter.app.core.guestnote.presentation.request

data class GuestNoteSendRequest(
    val content: String?,
    val signature: String?,
    val password: String?,
    val fileIds: List<String>?,
    val draftId: String? = null
)
