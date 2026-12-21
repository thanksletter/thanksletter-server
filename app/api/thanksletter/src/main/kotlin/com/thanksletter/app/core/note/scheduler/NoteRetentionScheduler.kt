package com.thanksletter.app.core.note.scheduler

import com.thanksletter.app.core.note.facade.NoteRetentionFacade
import com.thanksletter.app.log
import com.thanksletter.modules.lock.DistributedLock
import java.time.Instant
import java.util.concurrent.TimeUnit.MINUTES
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class NoteRetentionScheduler(
    private val noteRetentionFacade: NoteRetentionFacade
) {

    @Scheduled(
        cron = "0 0 4 * * *",
        zone = "Asia/Seoul"
    )
    @DistributedLock(
        name = "note-retention",
        keys = ["'all'"],
        leaseTime = 30,
        timeUnit = MINUTES
    )
    fun deleteExpiredNotes() {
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
}
