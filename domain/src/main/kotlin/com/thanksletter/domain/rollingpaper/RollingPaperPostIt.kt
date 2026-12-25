package com.thanksletter.domain.rollingpaper

import java.time.Duration
import java.time.Instant

class RollingPaperPostIt(
    val seq: Long,
    val rollingPaperSeq: Long,
    val authorUserSeq: Long?,
    val deleted: Boolean,
    val deletedAt: Instant?,
    val deleterUserSeq: Long?
) {

    companion object {
        val RESTORABLE_DURATION: Duration = Duration.ofSeconds(30)
    }

    fun isEditableBy(userSeq: Long): Boolean {
        return authorUserSeq == userSeq
    }

    fun isMovableBy(
        userSeq: Long,
        rollingPaper: RollingPaper
    ): Boolean {
        return authorUserSeq == userSeq
                || (!rollingPaper.group && rollingPaper.isOwnedBy(userSeq = userSeq))
    }

    fun isDeletableBy(
        userSeq: Long,
        rollingPaper: RollingPaper
    ): Boolean {
        return authorUserSeq == userSeq
                || rollingPaper.isOwnedBy(userSeq = userSeq)
    }

    fun isDeletedBy(userSeq: Long): Boolean {
        return deleterUserSeq == userSeq
    }

    fun isRestorableAt(restoredAt: Instant): Boolean {
        if (deletedAt == null) {
            return false
        }
        val restorableUntil = deletedAt.plus(RESTORABLE_DURATION)
        return !restoredAt.isAfter(restorableUntil)
    }
}
