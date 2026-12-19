package com.thanksletter.app.core.guestnote.facade

import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNotePasswordFailureCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteOpenResultDto
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.note.application.dto.NotePhotoDto
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.note.NotePhotoPolicy.VIEW_URL_EXPIRATION
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import java.time.ZoneOffset.UTC
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class GuestNoteFacade(
    private val guestNoteCommandService: GuestNoteCommandUseCase,
    private val guestNoteQueryService: GuestNoteQueryUseCase,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase,
    private val passwordEncoder: PasswordEncoder,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val GUEST_NOTE_OPEN_LOCK_KEY_PREFIX = "guest-note-open:"
    }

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

    fun openGuestNote(command: GuestNoteOpenCommand): GuestNoteOpenResultDto {
        val lockKey = "$GUEST_NOTE_OPEN_LOCK_KEY_PREFIX${command.linkToken}"
        val guestNote = lockExecutor.executeWithLock(key = lockKey) {
            findGuestNoteByPassword(command = command)
        }
        val photos = findPhotos(guestNoteSeq = guestNote.guestNoteSeq)
        return GuestNoteOpenResultDto(
            senderNickname = guestNote.senderNickname,
            content = guestNote.content,
            signature = guestNote.signature,
            photos = photos,
            sentAt = guestNote.sentAt.toInstant(UTC),
            expiresAt = guestNote.expiresAt.toInstant(UTC)
        )
    }

    private fun findGuestNoteByPassword(command: GuestNoteOpenCommand): GuestNoteOpenDto {
        val guestNote = guestNoteQueryService.findOpenableGuestNoteByLinkToken(
            linkToken = command.linkToken,
            now = command.openedAt
        )
        val matched = passwordEncoder.matches(
            command.password,
            guestNote.passwordHash
        )
        if (!matched) {
            guestNoteCommandService.recordGuestNotePasswordFailure(
                command = GuestNotePasswordFailureCommand(
                    guestNoteSeq = guestNote.guestNoteSeq,
                    failedAt = command.openedAt
                )
            )
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH)
        }
        if (0 < guestNote.failedAttemptCount) {
            guestNoteCommandService.resetGuestNotePasswordFailures(
                guestNoteSeq = guestNote.guestNoteSeq,
                resetAt = command.openedAt
            )
        }
        return guestNote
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

    private fun findPhotos(guestNoteSeq: Long): List<NotePhotoDto> {
        val images = imageQueryService.findImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = guestNoteSeq
        )
        return images.map {
            val url = imageFileStorageService.createViewUrl(
                objectKey = it.objectKey,
                expiration = VIEW_URL_EXPIRATION
            )
            NotePhotoDto(
                fileId = it.fileId,
                url = url
            )
        }
    }
}
