package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand

interface RollingPaperCommandUseCase {
    fun createRollingPaper(command: RollingPaperCreateCommand): String
}
