package com.thanksletter.domain.note

class NoteSeqs(private val values: List<Long>) {

    fun isAllIn(foundNoteSeqs: List<Long>): Boolean {
        return foundNoteSeqs.containsAll(values)
    }
}
