package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperPostItRestoreCommand

interface RollingPaperPostItCommandUseCase {
    fun createRollingPaperPostIt(command: RollingPaperPostItCreateCommand): String

    fun deleteRollingPaperPostIt(command: RollingPaperPostItDeleteCommand)

    fun restoreRollingPaperPostIt(command: RollingPaperPostItRestoreCommand)
}
