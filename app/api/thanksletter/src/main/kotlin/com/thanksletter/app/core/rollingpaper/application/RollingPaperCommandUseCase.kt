package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperUpdateCommand

interface RollingPaperCommandUseCase {
    fun createRollingPaper(command: RollingPaperCreateCommand): String

    fun updateRollingPaper(command: RollingPaperUpdateCommand)

    fun deleteRollingPaper(command: RollingPaperDeleteCommand)

    fun restoreRollingPaper(command: RollingPaperRestoreCommand)
}
