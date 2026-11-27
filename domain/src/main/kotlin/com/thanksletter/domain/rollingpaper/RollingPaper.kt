package com.thanksletter.domain.rollingpaper

class RollingPaper(
    val seq: Long,
    val userSeq: Long
) {

    fun isOwnedBy(userSeq: Long): Boolean {
        return this.userSeq == userSeq
    }
}
