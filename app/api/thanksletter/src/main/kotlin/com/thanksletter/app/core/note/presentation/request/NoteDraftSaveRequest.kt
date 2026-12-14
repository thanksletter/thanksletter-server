package com.thanksletter.app.core.note.presentation.request

data class NoteDraftSaveRequest(
    val recipientUserSeq: Long?,
    val content: String?,
    val signature: String?,
    val fileIds: List<String>?,
    val draftId: String? = null
)
