package com.thanksletter.app.core.rollingpaper.application

interface RollingPaperQueryUseCase {
    fun existsPersonalRollingPaperByUserSeq(userSeq: Long): Boolean
}
