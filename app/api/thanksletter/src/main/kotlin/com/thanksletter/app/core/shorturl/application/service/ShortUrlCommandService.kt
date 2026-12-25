package com.thanksletter.app.core.shorturl.application.service

import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.dto.command.ShortUrlCreateCommand
import com.thanksletter.app.core.shorturl.configuration.ShortUrlProperties
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_GENERATION_FAILED
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_REVOKED
import com.thanksletter.app.core.shorturl.exception.ShortUrlTypeException
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlJpaEntity
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlJpaEntity.Companion.CODE_LENGTH
import com.thanksletter.storage.rdb.core.shorturl.repository.ShortUrlCommandRepository
import com.thanksletter.storage.rdb.core.shorturl.repository.ShortUrlQueryRepository
import java.security.SecureRandom
import org.apache.commons.lang3.RandomStringUtils
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Isolation.READ_COMMITTED
import org.springframework.transaction.annotation.Transactional

@Service
class ShortUrlCommandService(
    private val shortUrlQueryRepository: ShortUrlQueryRepository,
    private val shortUrlCommandRepository: ShortUrlCommandRepository,
    private val shortUrlProperties: ShortUrlProperties
) : ShortUrlCommandUseCase {

    companion object {
        private const val MAX_GENERATION_ATTEMPTS = 5
        private const val SHORT_URL_PATH = "/s/"
        private val SECURE_RANDOM = SecureRandom()
    }

    @Transactional(isolation = READ_COMMITTED)
    override fun createShortUrl(command: ShortUrlCreateCommand): String {
        val existingShortUrl = shortUrlQueryRepository.findByTargetTypeAndTargetToken(
            targetType = command.targetType,
            targetToken = command.targetToken
        )
        if (existingShortUrl != null) {
            return toShortUrl(shortUrl = existingShortUrl)
        }
        repeat(times = MAX_GENERATION_ATTEMPTS) {
            shortUrlCommandRepository.insertIgnoringDuplicate(
                code = generateCode(),
                targetType = command.targetType,
                targetToken = command.targetToken
            )
            val shortUrl = shortUrlQueryRepository.findByTargetTypeAndTargetToken(
                targetType = command.targetType,
                targetToken = command.targetToken
            )
            if (shortUrl != null) {
                return toShortUrl(shortUrl = shortUrl)
            }
        }
        throw ShortUrlTypeException.from(codeAndMessage = SHORT_URL_GENERATION_FAILED)
    }

    private fun toShortUrl(shortUrl: ShortUrlJpaEntity): String {
        if (shortUrl.deleted) {
            throw ShortUrlTypeException.from(codeAndMessage = SHORT_URL_REVOKED)
        }
        return shortUrlProperties.baseUrl + SHORT_URL_PATH + shortUrl.code
    }

    private fun generateCode(): String {
        return RandomStringUtils.random(CODE_LENGTH, 0, 0, true, true, null, SECURE_RANDOM)
    }
}
