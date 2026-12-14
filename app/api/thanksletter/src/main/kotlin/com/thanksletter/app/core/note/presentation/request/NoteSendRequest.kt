package com.thanksletter.app.core.note.presentation.request

data class NoteSendRequest(
    val recipientUserSeq: Long?,
    val content: String?,
    val signature: String?,
    val fileIds: List<String>?,
    val draftId: String? = null
)
