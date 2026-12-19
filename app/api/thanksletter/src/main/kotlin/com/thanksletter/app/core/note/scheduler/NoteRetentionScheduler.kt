package com.thanksletter.app.core.note.scheduler

import com.thanksletter.app.core.note.facade.NoteRetentionFacade
import com.thanksletter.app.log
import com.thanksletter.modules.lock.LockExecutor
import java.time.Duration
import java.time.Instant
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class NoteRetentionScheduler(
    private val noteRetentionFacade: NoteRetentionFacade,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val LOCK_KEY = "note-retention"
        private val LOCK_EXPIRATION: Duration = Duration.ofMinutes(30)
    }

    @Scheduled(
        cron = "0 0 4 * * *",
        zone = "Asia/Seoul"
    )
    fun deleteExpiredNotes() {
        val executed = lockExecutor.executeIfLockAcquired(
            key = LOCK_KEY,
            expiration = LOCK_EXPIRATION
        ) {
            val result = noteRetentionFacade.deleteExpiredNotes(now = Instant.now())
            log.info(
                "쪽지 보관 기간 정리를 완료했습니다. 휴지통: {}, 임시 저장: {}, 보낸 쪽지: {}, 수락 전 비회원 쪽지: {}, 수락한 비회원 쪽지: {}",
                result.trashNoteCount,
                result.noteDraftCount,
                result.sentNoteCount,
                result.unacceptedGuestNoteCount,
                result.acceptedGuestNoteCount
            )
        }
        if (!executed) {
            log.info("다른 서버가 쪽지 보관 기간 정리를 실행하고 있습니다.")
        }
    }
}
