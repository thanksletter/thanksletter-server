package com.thanksletter.app.core.rollingpaper.application

import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperAnonymousParticipantCreateCommand

interface RollingPaperAnonymousParticipantCommandUseCase {
    fun registerAnonymousParticipant(command: RollingPaperAnonymousParticipantCreateCommand)
}
