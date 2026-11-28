package com.thanksletter.app.core.shorturl.application.service

import com.thanksletter.app.core.shorturl.application.ShortUrlQueryUseCase
import com.thanksletter.app.core.shorturl.configuration.ShortUrlProperties
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_NOT_FOUND
import com.thanksletter.app.core.shorturl.exception.ShortUrlTypeException
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType.FRIEND_INVITATION
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType.ROLLING_PAPER_SHARE
import com.thanksletter.storage.rdb.core.shorturl.repository.ShortUrlQueryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ShortUrlQueryService(
    private val shortUrlQueryRepository: ShortUrlQueryRepository,
    private val shortUrlProperties: ShortUrlProperties
) : ShortUrlQueryUseCase {

    companion object {
        private const val FRIEND_INVITATION_PATH = "/friends/invitations/"
        private const val ROLLING_PAPER_SHARE_PATH = "/rolling-papers/shared/"
    }

    @Transactional(readOnly = true)
    override fun findRedirectUrlByCode(code: String): String {
        val shortUrl = shortUrlQueryRepository.findActiveByCode(code = code)
            ?: throw ShortUrlTypeException.from(codeAndMessage = SHORT_URL_NOT_FOUND)
        val path = when (shortUrl.targetType) {
            FRIEND_INVITATION -> FRIEND_INVITATION_PATH
            ROLLING_PAPER_SHARE -> ROLLING_PAPER_SHARE_PATH
        }
        return shortUrlProperties.redirectBaseUrl + path + shortUrl.targetToken
    }
}
