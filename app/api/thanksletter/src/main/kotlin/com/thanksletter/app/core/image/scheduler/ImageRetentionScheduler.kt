package com.thanksletter.app.core.image.scheduler

import com.thanksletter.app.core.image.facade.ImageRetentionFacade
import com.thanksletter.app.log
import com.thanksletter.modules.lock.LockExecutor
import java.time.Duration
import java.time.Instant
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class ImageRetentionScheduler(
    private val imageRetentionFacade: ImageRetentionFacade,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val LOCK_KEY = "image-retention"
        private val LOCK_EXPIRATION: Duration = Duration.ofMinutes(30)
    }

    // 쪽지 보관 기간 정리(04:00)로 연결이 끊긴 사진까지 같은 날 정리하도록 그 뒤에 실행한다.
    @Scheduled(
        cron = "0 30 4 * * *",
        zone = "Asia/Seoul"
    )
    fun deleteUnattachedImages() {
        val executed = lockExecutor.executeIfLockAcquired(
            key = LOCK_KEY,
            expiration = LOCK_EXPIRATION
        ) {
            val count = imageRetentionFacade.deleteUnattachedImages(now = Instant.now())
            log.info("연결되지 않은 사진 정리를 완료했습니다. 사진: {}", count)
        }
        if (!executed) {
            log.info("다른 서버가 연결되지 않은 사진 정리를 실행하고 있습니다.")
        }
    }
}
