package com.thanksletter.app.test.common

import com.thanksletter.app.common.DatabaseTestBase
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.boot.test.web.server.LocalManagementPort
import org.springframework.http.HttpStatus.NOT_FOUND
import org.springframework.http.HttpStatus.OK

@AutoConfigureObservability(tracing = false)
@DisplayName(value = "[IntegrationTest] 서버 지표 통합 테스트")
@SpringBootTest(
    webEnvironment = RANDOM_PORT,
    properties = [
        "management.server.port=0",
        "management.endpoints.web.exposure.include=prometheus",
        "management.metrics.distribution.slo.http.server.requests=500ms",
        "server.tomcat.mbeanregistry.enabled=true"
    ]
)
internal class MetricsIntegrationTest : DatabaseTestBase() {

    companion object {
        private const val METRICS_PATH = "/actuator/prometheus"
        private const val HEALTH_CHECK_PATH = "/api/health"
    }

    @Autowired
    private lateinit var restTemplate: TestRestTemplate

    @LocalManagementPort
    private var managementPort: Int = 0

    @Test
    @DisplayName(value = "지표 전용 포트로 조회하면 JVM, 요청, 커넥션, 스레드 지표를 응답한다.")
    fun metricsResponseTest() {
        restTemplate.getForEntity(HEALTH_CHECK_PATH, String::class.java)

        val response = restTemplate.getForEntity("http://localhost:$managementPort$METRICS_PATH", String::class.java)
        val metrics = response.body.orEmpty()

        assertAll(
            { assertEquals(OK, response.statusCode) },
            { assertTrue(metrics.contains("jvm_memory_used_bytes")) },
            { assertTrue(metrics.contains("http_server_requests_seconds_bucket")) },
            { assertTrue(metrics.contains("hikaricp_connections_active")) },
            { assertTrue(metrics.contains("tomcat_threads_busy_threads")) }
        )
    }

    @Test
    @DisplayName(value = "서비스 포트로 조회하면 지표를 응답하지 않는다.")
    fun servicePortMetricsRejectionTest() {
        val response = restTemplate.getForEntity(METRICS_PATH, String::class.java)

        assertEquals(NOT_FOUND, response.statusCode)
    }
}
