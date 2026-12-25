package com.thanksletter.app.test.shorturl.integrationtest

import com.thanksletter.app.common.ConcurrencyExecutor
import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.common.DatabaseTestBase.Companion.SHORT_URL_BASE_URL
import com.thanksletter.app.core.shorturl.application.ShortUrlCommandUseCase
import com.thanksletter.app.core.shorturl.application.dto.command.ShortUrlCreateCommand
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_REVOKED
import com.thanksletter.app.core.shorturl.exception.ShortUrlTypeException
import com.thanksletter.domain.shorturl.ShortUrlTargetType.FRIEND_INVITATION
import com.thanksletter.domain.shorturl.ShortUrlTargetType.ROLLING_PAPER_SHARE
import com.thanksletter.storage.rdb.core.shorturl.repository.ShortUrlQueryRepository
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] ShortURL 생성 통합 테스트")
internal class ShortUrlCommandIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val TARGET_TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
        private const val CONCURRENT_REQUEST_COUNT = 5
        private val SHORT_URL_PATTERN = Regex(pattern = "^https://tl\\.example/s/[A-Za-z0-9]{8}$")
    }

    @Autowired
    private lateinit var shortUrlCommandService: ShortUrlCommandUseCase

    @Autowired
    private lateinit var shortUrlQueryRepository: ShortUrlQueryRepository

    @Test
    @DisplayName(value = "ShortURL을 생성하면 8자 코드가 저장되고 ShortURL 주소를 응답한다.")
    fun shortUrlCreateTest() {
        val command = ShortUrlCreateCommand(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        val shortUrl = shortUrlCommandService.createShortUrl(command = command)

        val savedShortUrl = shortUrlQueryRepository.findByTargetTypeAndTargetToken(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        assertAll(
            { assertTrue(SHORT_URL_PATTERN.matches(input = shortUrl)) },
            { assertEquals(shortUrl.removePrefix(prefix = "$SHORT_URL_BASE_URL/s/"), savedShortUrl?.code) },
            { assertEquals(FRIEND_INVITATION, savedShortUrl?.targetType) }
        )
    }

    @Test
    @DisplayName(value = "같은 대상으로 다시 생성하면 같은 ShortURL을 응답한다.")
    fun sameTargetShortUrlCreateTest() {
        val command = ShortUrlCreateCommand(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        val firstShortUrl = shortUrlCommandService.createShortUrl(command = command)

        val secondShortUrl = shortUrlCommandService.createShortUrl(command = command)

        val savedShortUrl = shortUrlQueryRepository.findByTargetTypeAndTargetToken(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        assertAll(
            { assertEquals(firstShortUrl, secondShortUrl) },
            { assertEquals("$SHORT_URL_BASE_URL/s/${savedShortUrl?.code}", secondShortUrl) }
        )
    }

    @Test
    @DisplayName(value = "같은 토큰이어도 대상 종류가 다르면 다른 ShortURL을 생성한다.")
    fun differentTargetTypeShortUrlCreateTest() {
        val firstShortUrlCreateCommand = ShortUrlCreateCommand(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        val friendInvitationShortUrl = shortUrlCommandService.createShortUrl(command = firstShortUrlCreateCommand)

        val secondShortUrlCreateCommand = ShortUrlCreateCommand(
            targetType = ROLLING_PAPER_SHARE,
            targetToken = TARGET_TOKEN
        )
        val rollingPaperShareShortUrl = shortUrlCommandService.createShortUrl(command = secondShortUrlCreateCommand)

        val friendInvitation = shortUrlQueryRepository.findByTargetTypeAndTargetToken(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        val rollingPaperShare = shortUrlQueryRepository.findByTargetTypeAndTargetToken(
            targetType = ROLLING_PAPER_SHARE,
            targetToken = TARGET_TOKEN
        )
        assertAll(
            { assertNotEquals(friendInvitationShortUrl, rollingPaperShareShortUrl) },
            { assertEquals("$SHORT_URL_BASE_URL/s/${friendInvitation?.code}", friendInvitationShortUrl) },
            { assertEquals("$SHORT_URL_BASE_URL/s/${rollingPaperShare?.code}", rollingPaperShareShortUrl) }
        )
    }

    @Test
    @DisplayName(value = "같은 대상으로 동시에 생성해도 ShortURL은 하나만 저장되고 모두 같은 주소를 응답한다.")
    fun concurrentSameTargetShortUrlCreateTest() {
        val command = ShortUrlCreateCommand(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        val results = ConcurrencyExecutor.run(
            tasks = List(size = CONCURRENT_REQUEST_COUNT) {
                {
                    shortUrlCommandService.createShortUrl(command = command)
                }
            }
        )

        val shortUrls = results.map { it.getOrThrow() }
        val savedShortUrl = shortUrlQueryRepository.findByTargetTypeAndTargetToken(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        assertAll(
            { assertEquals(1, shortUrls.toSet().size) },
            { assertEquals("$SHORT_URL_BASE_URL/s/${savedShortUrl?.code}", shortUrls.first()) }
        )
    }

    @Test
    @DisplayName(value = "삭제된 ShortURL의 대상으로 다시 생성하면 ShortUrlTypeException이 발생한다.")
    fun revokedShortUrlCreateTest() {
        val command = ShortUrlCreateCommand(
            targetType = FRIEND_INVITATION,
            targetToken = TARGET_TOKEN
        )
        shortUrlCommandService.createShortUrl(command = command)
        updateShortUrlDeleted()

        val exception = assertThrows<ShortUrlTypeException> {
            shortUrlCommandService.createShortUrl(command = command)
        }

        assertEquals(SHORT_URL_REVOKED, exception.codeAndMessage)
    }
}
