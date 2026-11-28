package com.thanksletter.app.test.shorturl.integrationtest

import com.thanksletter.app.common.DatabaseTestBase
import com.thanksletter.app.common.DatabaseTestBase.Companion.SHORT_URL_REDIRECT_BASE_URL
import com.thanksletter.app.core.shorturl.application.ShortUrlQueryUseCase
import com.thanksletter.app.core.shorturl.exception.ShortUrlCodeAndMessage.SHORT_URL_NOT_FOUND
import com.thanksletter.app.core.shorturl.exception.ShortUrlTypeException
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType.FRIEND_INVITATION
import com.thanksletter.storage.rdb.core.shorturl.entity.ShortUrlTargetType.ROLLING_PAPER_SHARE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired

@DisplayName(value = "[IntegrationTest] ShortURL 이동 주소 조회 통합 테스트")
internal class ShortUrlQueryIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val CODE = "aB3xK9pQ"
        private const val TARGET_TOKEN = "Ab3dE5gH7jK9mN1pQ3sT5vW7yZ9bC1dF"
    }

    @Autowired
    private lateinit var shortUrlQueryService: ShortUrlQueryUseCase

    @Test
    @DisplayName(value = "친구 초대 ShortURL은 친구 초대 화면 주소로 이동한다.")
    fun friendInvitationRedirectUrlTest() {
        insertShortUrl(
            code = CODE,
            targetType = FRIEND_INVITATION.name,
            targetToken = TARGET_TOKEN
        )

        val redirectUrl = shortUrlQueryService.findRedirectUrlByCode(code = CODE)

        assertEquals("$SHORT_URL_REDIRECT_BASE_URL/friends/invitations/$TARGET_TOKEN", redirectUrl)
    }

    @Test
    @DisplayName(value = "롤링 페이퍼 공유 ShortURL은 공유 롤링 페이퍼 화면 주소로 이동한다.")
    fun rollingPaperShareRedirectUrlTest() {
        insertShortUrl(
            code = CODE,
            targetType = ROLLING_PAPER_SHARE.name,
            targetToken = TARGET_TOKEN
        )

        val redirectUrl = shortUrlQueryService.findRedirectUrlByCode(code = CODE)

        assertEquals("$SHORT_URL_REDIRECT_BASE_URL/rolling-papers/shared/$TARGET_TOKEN", redirectUrl)
    }

    @Test
    @DisplayName(value = "대소문자만 다른 코드는 다른 ShortURL로 취급해 ShortUrlTypeException이 발생한다.")
    fun caseSensitiveCodeTest() {
        insertShortUrl(
            code = CODE,
            targetType = FRIEND_INVITATION.name,
            targetToken = TARGET_TOKEN
        )

        val exception = assertThrows<ShortUrlTypeException> {
            shortUrlQueryService.findRedirectUrlByCode(code = CODE.uppercase())
        }

        assertEquals(SHORT_URL_NOT_FOUND, exception.codeAndMessage)
    }

    @Test
    @DisplayName(value = "존재하지 않는 코드로 조회하면 ShortUrlTypeException이 발생한다.")
    fun missingCodeTest() {
        val exception = assertThrows<ShortUrlTypeException> {
            shortUrlQueryService.findRedirectUrlByCode(code = CODE)
        }

        assertEquals(SHORT_URL_NOT_FOUND, exception.codeAndMessage)
    }
}
