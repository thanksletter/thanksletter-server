package com.thanksletter.domain.note

object NoteDraftPolicy {

    const val MAX_COUNT = 20L

    fun isSaveLimitReached(savedCount: Long): Boolean {
        return savedCount >= MAX_COUNT
    }
}
