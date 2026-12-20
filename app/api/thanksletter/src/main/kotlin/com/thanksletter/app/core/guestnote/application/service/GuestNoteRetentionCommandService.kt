package com.thanksletter.app.core.guestnote.application.service

import com.thanksletter.app.core.guestnote.application.GuestNoteRetentionCommandUseCase
import com.thanksletter.app.core.image.application.ImageCommandUseCase
import com.thanksletter.domain.image.ImageType.GUEST_NOTE
import com.thanksletter.modules.lock.DistributedLock
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteCommandRepository
import com.thanksletter.storage.rdb.core.guestnote.repository.GuestNoteQueryRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset.UTC
import java.time.temporal.ChronoUnit.MICROS
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Isolation.READ_COMMITTED
import org.springframework.transaction.annotation.Transactional

@Service
class GuestNoteRetentionCommandService(
    private val guestNoteQueryRepository: GuestNoteQueryRepository,
    private val guestNoteCommandRepository: GuestNoteCommandRepository,
    private val imageCommandService: ImageCommandUseCase
) : GuestNoteRetentionCommandUseCase {

    @Transactional(isolation = READ_COMMITTED)
    @DistributedLock(
        name = "guest-note-retention",
        keys = ["'unaccepted'"],
        leaseTime = 60
    )
    override fun deleteExpiredUnacceptedGuestNotes(
        expiredBefore: Instant,
        size: Int
    ): Int {
        val guestNoteSeqs = guestNoteQueryRepository.findUnacceptedSeqsExpiredBefore(
            expiredBefore = toLocalDateTime(instant = expiredBefore),
            size = size
        )
        if (guestNoteSeqs.isEmpty()) {
            return 0
        }
        guestNoteCommandRepository.deleteUnacceptedBySeqsAndExpiredBefore(
            guestNoteSeqs = guestNoteSeqs,
            expiredBefore = toLocalDateTime(instant = expiredBefore)
        )
        val deletedSeqs = guestNoteSeqs - guestNoteQueryRepository.findSeqsBySeqs(guestNoteSeqs = guestNoteSeqs).toSet()
        if (deletedSeqs.isNotEmpty()) {
            imageCommandService.deleteImagesByImageTypeAndTargetSeqs(
                imageType = GUEST_NOTE,
                targetSeqs = deletedSeqs
            )
        }
        return deletedSeqs.size
    }

    @Transactional(isolation = READ_COMMITTED)
    @DistributedLock(
        name = "guest-note-retention",
        keys = ["'accepted'"],
        leaseTime = 60
    )
    override fun deleteExpiredAcceptedGuestNotes(
        expiredBefore: Instant,
        size: Int
    ): Int {
        val guestNoteSeqs = guestNoteQueryRepository.findAcceptedSeqsExpiredBefore(
            expiredBefore = toLocalDateTime(instant = expiredBefore),
            size = size
        )
        if (guestNoteSeqs.isEmpty()) {
            return 0
        }
        return guestNoteCommandRepository.deleteBySeqs(guestNoteSeqs = guestNoteSeqs).toInt()
    }

    private fun toLocalDateTime(instant: Instant): LocalDateTime {
        return LocalDateTime.ofInstant(instant.truncatedTo(MICROS), UTC)
    }
}
