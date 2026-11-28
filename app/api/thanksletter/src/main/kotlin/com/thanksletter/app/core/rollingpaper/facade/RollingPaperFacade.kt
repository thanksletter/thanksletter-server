package com.thanksletter.app.core.rollingpaper.facade

import com.thanksletter.app.core.rollingpaper.application.RollingPaperCommandUseCase
import com.thanksletter.app.core.rollingpaper.application.RollingPaperQueryUseCase
import com.thanksletter.app.core.rollingpaper.application.command.RollingPaperCreateCommand
import com.thanksletter.app.core.rollingpaper.application.dto.RollingPaperShareLinkDto
import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.command.ShortUrlCreateCommand
import com.thanksletter.modules.auth.user.ThanksLetterUser
import com.thanksletter.modules.lock.LockExecutor
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType.ROLLING_PAPER_SHARE
import org.springframework.stereotype.Component

@Component
class RollingPaperFacade(
    private val rollingPaperCommandService: RollingPaperCommandUseCase,
    private val rollingPaperQueryService: RollingPaperQueryUseCase,
    private val shortUrlCommandService: ShortUrlCommandUseCase,
    private val lockExecutor: LockExecutor
) {

    companion object {
        private const val ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX = "rolling-paper-create"
    }

    fun createRollingPaper(command: RollingPaperCreateCommand): String {
        val rollingPaperId = lockExecutor.executeWithLockWithoutWait(key = createRollingPaperCreateLockKey(userSeq = command.userSeq)) {
            rollingPaperCommandService.createRollingPaper(command = command)
        }
        return rollingPaperId
    }

    fun issueRollingPaperShareLink(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): RollingPaperShareLinkDto {
        val shareToken = rollingPaperQueryService.findShareTokenByRollingPaperIdAndUser(
            rollingPaperId = rollingPaperId,
            tlUser = tlUser
        )
        val shareLink = createShareLink(shareToken = shareToken)
        return shareLink
    }

    fun reissueRollingPaperShareLink(
        tlUser: ThanksLetterUser,
        rollingPaperId: String
    ): RollingPaperShareLinkDto {
        val shareToken = rollingPaperCommandService.reissueRollingPaperShareToken(
            tlUser = tlUser,
            rollingPaperId = rollingPaperId
        )
        val shareLink = createShareLink(shareToken = shareToken)
        return shareLink
    }

    private fun createShareLink(shareToken: String): RollingPaperShareLinkDto {
        val shortUrl = shortUrlCommandService.createShortUrl(
            command = ShortUrlCreateCommand(
                targetType = ROLLING_PAPER_SHARE,
                targetToken = shareToken
            )
        )
        val shareLink = RollingPaperShareLinkDto(
            shareToken = shareToken,
            shortUrl = shortUrl
        )
        return shareLink
    }

    private fun createRollingPaperCreateLockKey(userSeq: Long): String {
        return "$ROLLING_PAPER_CREATE_LOCK_KEY_PREFIX:$userSeq"
    }
}
