package com.thanksletter.app.test.user.unittest

import com.fasterxml.jackson.databind.ObjectMapper
import com.thanksletter.external.oauth.kakao.KakaoOAuthClient
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.time.Duration
import org.springframework.web.util.UriComponentsBuilder

class KakaoOAuthClientUnitTest : DescribeSpec(body = {
    val kakaoOAuthClient = KakaoOAuthClient(
        clientId = "client-id",
        clientSecret = "client-secret",
        redirectUri = "https://www.thanksletter.com/login/callback",
        connectTimeout = Duration.ofSeconds(1),
        readTimeout = Duration.ofSeconds(1),
        maxResponseBytes = 1_024,
        objectMapper = ObjectMapper()
    )

    describe(name = "카카오 로그인 주소 생성") {
        context(name = "로그인 주소를 생성하면") {
            it(name = "닉네임과 프로필 사진 동의항목을 요청한다.") {
                val authorizationUrl = kakaoOAuthClient.createAuthorizationUrl(state = "state")

                val queryParams = UriComponentsBuilder.fromUriString(authorizationUrl).build().queryParams
                queryParams.getFirst("scope") shouldBe "profile_nickname,profile_image"
            }
        }
    }
})
