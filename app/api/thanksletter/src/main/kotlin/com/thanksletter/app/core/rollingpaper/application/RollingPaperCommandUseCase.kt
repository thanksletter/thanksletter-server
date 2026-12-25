package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.dto.command.PersonalRollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperDeleteCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperJoinCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperLinkStatusUpdateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperRestoreCommand
import com.thanksletter.app.core.rollingpaper.application.dto.command.RollingPaperUpdateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser

interface RollingPaperCommandUseCase {
    fun createRollingPaper(command: RollingPaperCreateCommand): String

    fun createPersonalRollingPaperIfAbsent(command: PersonalRollingPaperCreateCommand)

    fun updateRollingPaper(
        tlUser: ThanksLetterUser,
        command: RollingPaperUpdateCommand
    )

    fun updateRollingPaperLinkStatus(
        tlUser: ThanksLetterUser,
        command: RollingPaperLinkStatusUpdateCommand
    )

    fun reissueRollingPaperShareToken(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): String

    fun deleteRollingPaper(
        tlUser: ThanksLetterUser,
        command: RollingPaperDeleteCommand
    )

    fun restoreRollingPaper(
        tlUser: ThanksLetterUser,
        command: RollingPaperRestoreCommand
    )

    fun joinRollingPaperByShareToken(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        command: RollingPaperJoinCommand
    ): String

    fun leaveRollingPaper(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    )

    fun removeRollingPaperMember(
        tlUser: ThanksLetterUser,
        rollingPaperId: String,
        memberUserSeq: Long
    )
}
