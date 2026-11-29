package com.thanksletter.domain.rollingpaper

class RollingPaper(
    val seq: Long,
    val userSeq: Long,
    val group: Boolean
) {

    fun isOwnedBy(userSeq: Long): Boolean {
        return this.userSeq == userSeq
    }
}
