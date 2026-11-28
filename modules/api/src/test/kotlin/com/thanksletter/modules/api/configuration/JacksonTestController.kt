package com.thanksletter.modules.api.configuration

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class JacksonTestController {

    @PostMapping(path = ["/test/statuses"])
    fun receiveStatus(@RequestBody request: JacksonTestRequest): ResponseEntity<Unit> {
        val response = ResponseEntity.noContent().build<Unit>()
        return response
    }
}
