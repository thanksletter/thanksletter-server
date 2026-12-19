package com.thanksletter.app.core.guestnote.facade

import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.modules.auth.user.ThanksLetterUser
import org.springframework.stereotype.Component

@Component
class GuestNoteFacade(
    private val guestNoteCommandService: GuestNoteCommandUseCase,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase
) {

    fun sendGuestNote(
        tlUser: ThanksLetterUser,
        command: GuestNoteSendCommand
    ): GuestNoteSendResultDto {
        validateUploaded(
            tlUser = tlUser,
            fileIds = command.fileIds
        )
        return guestNoteCommandService.sendGuestNote(
            tlUser = tlUser,
            command = command
        )
    }

    private fun validateUploaded(
        tlUser: ThanksLetterUser,
        fileIds: List<String>
    ) {
        if (fileIds.isEmpty()) {
            return
        }
        val uploads = imageQueryService.findUploadsToValidate(
            userSeq = tlUser.userSeq,
            fileIds = fileIds,
            reuseDraftPhotos = false
        )
        imageFileStorageService.validateUploaded(uploads = uploads)
    }
}
