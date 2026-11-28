package com.thanksletter.storage.rdb.core.rollingpaper.repository

interface RollingPaperPostItReportQueryRepository {
    fun existsByRollingPaperPostItSeqAndReporterUserSeq(
        rollingPaperPostItSeq: Long,
        reporterUserSeq: Long
    ): Boolean
}
