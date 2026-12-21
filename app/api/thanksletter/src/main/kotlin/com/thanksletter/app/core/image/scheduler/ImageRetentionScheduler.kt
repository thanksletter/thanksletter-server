package com.thanksletter.app.core.image.scheduler

import com.thanksletter.app.core.image.facade.ImageRetentionFacade
import com.thanksletter.app.log
import com.thanksletter.modules.lock.DistributedLock
import java.time.Instant
import java.util.concurrent.TimeUnit.MINUTES
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class ImageRetentionScheduler(
    private val imageRetentionFacade: ImageRetentionFacade
) {

    // 쪽지 보관 기간 정리(04:00)로 연결이 끊긴 사진까지 같은 날 정리하도록 그 뒤에 실행한다.
    @Scheduled(
        cron = "0 30 4 * * *",
        zone = "Asia/Seoul"
    )
    @DistributedLock(
        name = "image-retention",
        keys = ["'all'"],
        leaseTime = 30,
        timeUnit = MINUTES
    )
    fun deleteUnattachedImages() {
        val count = imageRetentionFacade.deleteUnattachedImages(now = Instant.now())
        log.info("연결되지 않은 사진 정리를 완료했습니다. 사진: {}", count)
    }
}
