package com.thanksletter.app.core.shorturl.presentation

import com.thanksletter.app.core.shorturl.application.ShortUrlQueryUseCase
import java.net.URI
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController

@RestController
class ShortUrlQueryApi(
    private val shortUrlQueryService: ShortUrlQueryUseCase,
    private val validator: ShortUrlClientValidator
) {

    companion object {
        private const val REFERRER_POLICY_HEADER = "Referrer-Policy"
        private const val NO_REFERRER = "no-referrer"
    }

    @GetMapping(path = ["/s/{code}"])
    fun redirectByCode(@PathVariable(name = "code") code: String): ResponseEntity<Unit> {
        validator.validateCode(code = code)
        val redirectUrl = shortUrlQueryService.findRedirectUrlByCode(code = code)
        val response = ResponseEntity.status(302)
            .location(URI.create(redirectUrl))
            .cacheControl(CacheControl.noStore())
            .header(REFERRER_POLICY_HEADER, NO_REFERRER)
            .build<Unit>()
        return response
    }
}
