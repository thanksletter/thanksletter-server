package com.thanksletter.app.core.note.application.dto

data class NoteRetentionResultDto(
    val trashNoteCount: Int,
    val noteDraftCount: Int,
    val sentNoteCount: Int,
    val unacceptedGuestNoteCount: Int,
    val acceptedGuestNoteCount: Int
)
