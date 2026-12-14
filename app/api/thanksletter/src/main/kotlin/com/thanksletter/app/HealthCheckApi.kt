package com.thanksletter.app

import com.thanksletter.modules.api.codeandmessage.CommonCodeAndMessage.OK
import com.thanksletter.modules.api.response.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class HealthCheckApi {

    @GetMapping(path = ["/api/health"])
    fun checkHealth(): ApiResponse<Unit> {
        return ApiResponse.from(codeAndMessage = OK)
    }
}
