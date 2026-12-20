package com.thanksletter.app.core.guestnote.facade

import com.thanksletter.app.core.friend.facade.FriendLockKeyGenerator
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteQueryUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNoteAcceptCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteOpenCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteTransferCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteAcceptResultDto
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteOpenResultDto
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteOpenDto
import com.thanksletter.app.core.image.application.ImageFileStorageUseCase
import com.thanksletter.app.core.image.application.ImageQueryUseCase
import com.thanksletter.app.core.note.application.dto.NotePhotoDto
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.domain.note.NotePhotoPolicy.VIEW_URL_EXPIRATION
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import java.time.ZoneOffset.UTC
import org.springframework.stereotype.Component

@Component
class GuestNoteFacade(
    private val guestNoteCommandService: GuestNoteCommandUseCase,
    private val guestNoteQueryService: GuestNoteQueryUseCase,
    private val guestNotePasswordVerifier: GuestNotePasswordVerifier,
    private val imageQueryService: ImageQueryUseCase,
    private val imageFileStorageService: ImageFileStorageUseCase,
    private val lockExecutor: LockExecutor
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

    fun openGuestNote(command: GuestNoteOpenCommand): GuestNoteOpenResultDto {
        val guestNote = guestNotePasswordVerifier.findVerifiedGuestNote(
            linkToken = command.linkToken,
            password = command.password,
            verifiedAt = command.openedAt
        )
        val photos = findPhotos(guestNote = guestNote)
        val unchanged = guestNoteQueryService.existsGuestNoteByGuestNoteSeqAndPasswordHash(
            guestNoteSeq = guestNote.guestNoteSeq,
            passwordHash = guestNote.passwordHash
        )
        if (!unchanged) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH)
        }
        return GuestNoteOpenResultDto(
            senderNickname = guestNote.senderNickname,
            content = guestNote.content,
            signature = guestNote.signature,
            photos = photos,
            sentAt = guestNote.sentAt.toInstant(UTC),
            expiresAt = guestNote.expiresAt.toInstant(UTC)
        )
    }

    fun acceptGuestNote(
        tlUser: ThanksLetterUser,
        command: GuestNoteAcceptCommand
    ): GuestNoteAcceptResultDto {
        val guestNote = guestNotePasswordVerifier.findVerifiedGuestNote(
            linkToken = command.linkToken,
            password = command.password,
            verifiedAt = command.acceptedAt
        )
        val lockKey = FriendLockKeyGenerator.generate(
            source = tlUser.userSeq,
            target = guestNote.senderUserSeq
        )
        return lockExecutor.executeWithLock(key = lockKey) {
            guestNoteCommandService.transferGuestNote(
                tlUser = tlUser,
                command = GuestNoteTransferCommand(
                    guestNoteSeq = guestNote.guestNoteSeq,
                    verifiedPasswordHash = guestNote.passwordHash,
                    acceptedAt = command.acceptedAt
                )
            )
        }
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

    private fun findPhotos(guestNote: GuestNoteOpenDto): List<NotePhotoDto> {
        val acceptedNoteSeq = guestNote.acceptedNoteSeq
        val images = if (acceptedNoteSeq == null) {
            imageQueryService.findImagesByImageTypeAndTargetSeq(
                imageType = GUEST_NOTE,
                targetSeq = guestNote.guestNoteSeq
            )
        } else {
            imageQueryService.findImagesByImageTypeAndTargetSeq(
                imageType = NOTE,
                targetSeq = acceptedNoteSeq
            )
        }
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
