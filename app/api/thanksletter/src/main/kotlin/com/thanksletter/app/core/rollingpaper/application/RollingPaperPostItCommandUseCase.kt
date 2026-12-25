package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItLayoutUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItReportCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperPostItUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperSharedPostItCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface RollingPaperPostItCommandUseCase {
    fun createRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItCreateCommand
    ): String

    fun createSharedRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        command: RollingPaperSharedPostItCreateCommand
    ): String

    fun updateRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItUpdateCommand
    )

    fun updateRollingPaperPostItLayout(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItLayoutUpdateCommand
    )

    fun deleteRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItDeleteCommand
    )

    fun restoreRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItRestoreCommand
    )

    fun reportRollingPaperPostIt(
        tlUser: ThanksLetterUser,
        command: RollingPaperPostItReportCommand
    )
}
