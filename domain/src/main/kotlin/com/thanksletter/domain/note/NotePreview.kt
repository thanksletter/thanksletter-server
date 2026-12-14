package com.thanksletter.domain.note

object NotePreview {

    const val MAX_LENGTH = 40
    const val CONTENT_HEAD_MAX_LENGTH = 200
    private val GRAPHEME = Regex(pattern = "\\X")

    fun truncate(contentHead: String): String {
        val graphemes = GRAPHEME.findAll(input = contentHead).toList()
        val completeGraphemes = if (isCut(contentHead = contentHead)) graphemes.dropLast(n = 1) else graphemes
        val previewGraphemes = completeGraphemes.take(n = MAX_LENGTH)
        if (previewGraphemes.size == graphemes.size) {
            return contentHead
        }
        val endIndex = previewGraphemes.lastOrNull()?.let { it.range.last + 1 } ?: 0
        return contentHead.substring(
            startIndex = 0,
            endIndex = endIndex
        )
    }

    private fun isCut(contentHead: String): Boolean {
        return contentHead.codePointCount(0, contentHead.length) >= CONTENT_HEAD_MAX_LENGTH
    }
}
