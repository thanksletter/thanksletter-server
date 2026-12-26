package com.thanksletter.app.core.guestnote.application.service

import com.thanksletter.app.core.friend.application.FriendRequestCommandUseCase
import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteAcceptResultDto
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNotePasswordFailureCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteSendResultDto
import com.thanksletter.app.core.guestnote.application.dto.command.GuestNoteTransferCommand
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_ALREADY_ACCEPTED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_EXPIRED
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_NOT_FOUND
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_PASSWORD_MISMATCH
import com.thanksletter.app.core.guestnote.exception.GuestNoteCodeAndMessage.GUEST_NOTE_SENDER_SELF
import com.thanksletter.app.core.guestnote.exception.GuestNoteTypeException
import com.thanksletter.app.core.guestnote.persistence.GuestNoteTransferQueryRepository
import com.thanksletter.app.core.guestnote.persistence.dto.GuestNoteTransferDto
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.dto.command.ImageAttachCommand
import com.thanksletter.app.core.note.application.NoteCommandUseCase
import com.thanksletter.app.core.note.application.NoteDraftCommandUseCase
import com.thanksletter.app.core.note.application.dto.command.NoteGuestNoteCreateCommand
import com.thanksletter.app.core.user.application.UserQueryUseCase
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.domain.image.ImageType.NOTE
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.LINK_TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteCommandRepository
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteQueryRepository
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Isolation.READ_COMMITTED
import org.springframework.transaction.annotation.Transactional

@Service
class GuestNoteCommandService(
    private val guestNoteCommandRepository: GuestNoteCommandRepository,
    private val guestNoteQueryRepository: GuestNoteQueryRepository,
    private val guestNoteTransferQueryRepository: GuestNoteTransferQueryRepository,
    private val imageCommandService: ImageCommandUseCase,
    private val friendRequestCommandService: FriendRequestCommandUseCase,
    private val noteCommandService: NoteCommandUseCase,
    private val noteDraftCommandService: NoteDraftCommandUseCase,
    private val userQueryService: UserQueryUseCase,
    private val passwordEncoder: PasswordEncoder
) : GuestNoteCommandUseCase {

    companion object {
        private val SECURE_RANDOM = SecureRandom()
    }

    @Transactional
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun sendGuestNote(
        tlUser: ThanksLetterUser,
        command: GuestNoteSendCommand
    ): GuestNoteSendResultDto {
        val senderUserSeq = tlUser.userSeq
        val savedGuestNote = command.draftId?.let {
            guestNoteQueryRepository.findBySenderUserSeqAndDraftId(
                senderUserSeq = senderUserSeq,
                draftId = it
            )
        }
        val guestNote = if (savedGuestNote == null) {
            createGuestNote(
                senderUserSeq = senderUserSeq,
                command = command
            )
        } else {
            changeGuestNote(
                guestNote = savedGuestNote,
                command = command
            )
            savedGuestNote
        }
        val guestNoteSeq = guestNote.seq!!
        command.draftId?.let {
            noteDraftCommandService.deleteNoteDraft(
                tlUser = tlUser,
                draftId = it
            )
        }
        val imageAttachCommand = ImageAttachCommand(
            imageType = GUEST_NOTE,
            targetSeq = guestNoteSeq,
            fileIds = command.fileIds
        )
        imageCommandService.attachImages(
            userSeq = senderUserSeq,
            command = imageAttachCommand
        )
        return GuestNoteSendResultDto(
            guestNoteSeq = guestNoteSeq,
            linkToken = guestNote.linkToken,
            expiresAt = guestNote.expiresAt.toInstant(UTC)
        )
    }

    @Transactional(isolation = READ_COMMITTED)
    @DistributedLock(
        name = "friend",
        keys = ["userSeq", "senderUserSeq"],
        sorted = true,
        waitTime = 3
    )
    override fun transferGuestNote(
        tlUser: ThanksLetterUser,
        command: GuestNoteTransferCommand
    ): GuestNoteAcceptResultDto {
        val recipientUserSeq = tlUser.userSeq
        val guestNoteSeq = command.guestNoteSeq
        val guestNote = findGuestNoteByGuestNoteSeq(guestNoteSeq = guestNoteSeq)
        if (guestNote.isAccepted()) {
            return createAcceptedResult(
                guestNote = guestNote,
                recipientUserSeq = recipientUserSeq
            )
        }
        if (guestNote.isSentBy(userSeq = recipientUserSeq)) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_SENDER_SELF)
        }
        val claimed = guestNoteCommandRepository.claimByGuestNoteSeqAndPasswordHash(
            guestNoteSeq = guestNoteSeq,
            acceptedUserSeq = recipientUserSeq,
            passwordHash = command.verifiedPasswordHash,
            acceptedAt = LocalDateTime.ofInstant(command.acceptedAt.truncatedTo(SECONDS), UTC)
        )
        if (claimed == 0L) {
            val latestGuestNote = findGuestNoteByGuestNoteSeq(guestNoteSeq = guestNoteSeq)
            if (!latestGuestNote.isAccepted()) {
                throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_PASSWORD_MISMATCH)
            }
            return createAcceptedResult(
                guestNote = latestGuestNote,
                recipientUserSeq = recipientUserSeq
            )
        }
        val claimedGuestNote = findGuestNoteByGuestNoteSeq(guestNoteSeq = guestNoteSeq)
        friendRequestCommandService.createFriendDirectly(
            tlUser = tlUser,
            targetUserSeq = guestNote.senderUserSeq
        )
        val noteGuestNoteCreateCommand = NoteGuestNoteCreateCommand(
            senderUserSeq = guestNote.senderUserSeq,
            recipientUserSeq = recipientUserSeq,
            content = claimedGuestNote.content,
            signature = claimedGuestNote.signature,
            sentAt = guestNote.sentAt.toInstant(UTC)
        )
        val noteSeq = noteCommandService.createNoteByGuestNote(command = noteGuestNoteCreateCommand)
        guestNoteCommandRepository.markAcceptedNoteByGuestNoteSeqAndAcceptedUserSeq(
            guestNoteSeq = guestNoteSeq,
            acceptedUserSeq = recipientUserSeq,
            acceptedNoteSeq = noteSeq
        )
        imageCommandService.changeImageTargetByImageTypeAndTargetSeq(
            fromImageType = GUEST_NOTE,
            fromTargetSeq = guestNoteSeq,
            toImageType = NOTE,
            toTargetSeq = noteSeq
        )
        return GuestNoteAcceptResultDto(
            noteSeq = noteSeq,
            senderUserSeq = guestNote.senderUserSeq,
            senderNickname = userQueryService.findNicknameByUserSeq(userSeq = guestNote.senderUserSeq)
        )
    }

    @Transactional(isolation = READ_COMMITTED)
    @DistributedLock(
        name = "user",
        keys = ["userSeq"],
        waitTime = 3
    )
    override fun deleteSentGuestNote(
        tlUser: ThanksLetterUser,
        guestNoteSeq: Long
    ) {
        val deleted = guestNoteCommandRepository.deleteUnacceptedByGuestNoteSeqAndSenderUserSeq(
            guestNoteSeq = guestNoteSeq,
            senderUserSeq = tlUser.userSeq
        )
        if (deleted == 0L) {
            val guestNote = findGuestNoteByGuestNoteSeq(guestNoteSeq = guestNoteSeq)
            if (!guestNote.isSentBy(userSeq = tlUser.userSeq)) {
                throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)
            }
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_ALREADY_ACCEPTED)
        }
        imageCommandService.deleteImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = guestNoteSeq
        )
    }

    @Transactional
    override fun recordGuestNotePasswordFailure(command: GuestNotePasswordFailureCommand) {
        val failedAt = command.failedAt.truncatedTo(SECONDS)
        val lockedUntil = GuestNoteLockPolicy.calculateLockedUntil(now = failedAt)
        guestNoteCommandRepository.increaseFailedAttemptCountByGuestNoteSeq(
            guestNoteSeq = command.guestNoteSeq,
            failedAt = LocalDateTime.ofInstant(failedAt, UTC)
        )
        guestNoteCommandRepository.lockByGuestNoteSeqAndMaxFailedAttempts(
            guestNoteSeq = command.guestNoteSeq,
            maxFailedAttempts = MAX_FAILED_ATTEMPTS,
            lockedUntil = LocalDateTime.ofInstant(lockedUntil, UTC),
            lockedAt = LocalDateTime.ofInstant(failedAt, UTC)
        )
    }

    @Transactional
    override fun resetGuestNotePasswordFailures(
        guestNoteSeq: Long,
        resetAt: Instant
    ) {
        guestNoteCommandRepository.resetFailedAttemptCountByGuestNoteSeq(
            guestNoteSeq = guestNoteSeq,
            resetAt = LocalDateTime.ofInstant(resetAt.truncatedTo(SECONDS), UTC)
        )
    }

    private fun createGuestNote(
        senderUserSeq: Long,
        command: GuestNoteSendCommand
    ): GuestNoteJpaEntity {
        val expiresAt = GuestNoteLinkPolicy.calculateExpiresAt(now = command.sentAt).truncatedTo(SECONDS)
        val guestNote = GuestNoteJpaEntity(
            senderUserSeq = senderUserSeq,
            draftId = command.draftId,
            content = command.content,
            signature = command.signature,
            passwordHash = command.password?.let { passwordEncoder.encode(it) },
            linkToken = generateLinkToken(),
            expiresAt = LocalDateTime.ofInstant(expiresAt, UTC)
        )
        return guestNoteCommandRepository.save(guestNote = guestNote)
    }

    private fun changeGuestNote(
        guestNote: GuestNoteJpaEntity,
        command: GuestNoteSendCommand
    ) {
        val guestNoteSeq = guestNote.seq!!
        val changedAt = command.sentAt.truncatedTo(SECONDS)
        val expired = GuestNoteLinkPolicy.isExpired(
            expiresAt = guestNote.expiresAt.toInstant(UTC),
            now = changedAt
        )
        if (expired) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_EXPIRED)
        }
        val changed = guestNoteCommandRepository.changeUnacceptedByGuestNoteSeq(
            guestNoteSeq = guestNoteSeq,
            content = command.content,
            signature = command.signature,
            passwordHash = command.password?.let { passwordEncoder.encode(it) },
            changedAt = LocalDateTime.ofInstant(changedAt, UTC)
        )
        if (changed == 0L) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_ALREADY_ACCEPTED)
        }
        imageCommandService.deleteImagesByImageTypeAndTargetSeq(
            imageType = GUEST_NOTE,
            targetSeq = guestNoteSeq
        )
    }

    private fun findGuestNoteByGuestNoteSeq(guestNoteSeq: Long): GuestNoteTransferDto {
        return guestNoteTransferQueryRepository.findByGuestNoteSeq(guestNoteSeq = guestNoteSeq)
            ?: throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_NOT_FOUND)
    }

    private fun createAcceptedResult(
        guestNote: GuestNoteTransferDto,
        recipientUserSeq: Long
    ): GuestNoteAcceptResultDto {
        if (!guestNote.isAcceptedBy(userSeq = recipientUserSeq)) {
            throw GuestNoteTypeException.from(codeAndMessage = GUEST_NOTE_ALREADY_ACCEPTED)
        }
        return GuestNoteAcceptResultDto(
            noteSeq = guestNote.acceptedNoteSeq!!,
            senderUserSeq = guestNote.senderUserSeq,
            senderNickname = userQueryService.findNicknameByUserSeq(userSeq = guestNote.senderUserSeq)
        )
    }

    private fun generateLinkToken(): String {
        return RandomStringUtils.random(LINK_TOKEN_LENGTH, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
