package com.thanksletter.app.core.guestnote.application.service

import com.thanksletter.app.core.guestnote.application.GuestNoteCommandUseCase
import com.thanksletter.app.core.guestnote.application.command.GuestNotePasswordFailureCommand
import com.thanksletter.app.core.guestnote.application.command.GuestNoteSendCommand
import com.thanksletter.app.core.guestnote.application.dto.GuestNoteSendResultDto
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.app.core.image.application.command.ImageAttachCommand
import com.thanksletter.domain.guestnote.GuestNoteLinkPolicy
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy
import com.thanksletter.domain.guestnote.GuestNoteLockPolicy.MAX_FAILED_ATTEMPTS
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity
import com.thanksletter.storage.rdb.core.guestnote.entity.GuestNoteJpaEntity.Companion.LINK_TOKEN_LENGTH
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteCommandRepository
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.SECONDS
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class GuestNoteCommandService(
    private val guestNoteCommandRepository: GuestNoteCommandRepository,
    private val imageCommandService: ImageCommandUseCase,
    private val passwordEncoder: PasswordEncoder
) : GuestNoteCommandUseCase {

    companion object {
        private val SECURE_RANDOM = SecureRandom()
    }

    @Transactional
    override fun sendGuestNote(
        tlUser: ThanksLetterUser,
        command: GuestNoteSendCommand
    ): GuestNoteSendResultDto {
        val senderUserSeq = tlUser.userSeq
        val expiresAt = GuestNoteLinkPolicy.calculateExpiresAt(now = command.sentAt).truncatedTo(SECONDS)
        val passwordHash = passwordEncoder.encode(command.password)
        val guestNote = guestNoteCommandRepository.save(
            guestNote = GuestNoteJpaEntity(
                senderUserSeq = senderUserSeq,
                content = command.content,
                signature = command.signature,
                passwordHash = passwordHash,
                linkToken = generateLinkToken(),
                expiresAt = LocalDateTime.ofInstant(expiresAt, UTC)
            )
        )
        val guestNoteSeq = guestNote.seq!!
        imageCommandService.attachImages(
            userSeq = senderUserSeq,
            command = ImageAttachCommand(
                imageType = GUEST_NOTE,
                targetSeq = guestNoteSeq,
                fileIds = command.fileIds
            )
        )
        return GuestNoteSendResultDto(
            guestNoteSeq = guestNoteSeq,
            linkToken = guestNote.linkToken,
            expiresAt = expiresAt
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

    private fun generateLinkToken(): String {
        return RandomStringUtils.random(LINK_TOKEN_LENGTH, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
