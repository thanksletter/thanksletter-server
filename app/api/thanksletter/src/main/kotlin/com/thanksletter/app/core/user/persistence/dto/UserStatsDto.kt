package com.thanksletter.app.core.user.persistence.dto

data class UserStatsDto(
    val receivedNoteCount: Long,
    val sentNoteCount: Long,
    val friendCount: Long,
    val postItCount: Long,
    val rollingPaperCount: Long
)
