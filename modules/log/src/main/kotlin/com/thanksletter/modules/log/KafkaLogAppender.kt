package com.thanksletter.modules.log

import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.UnsynchronizedAppenderBase
import ch.qos.logback.core.encoder.Encoder
import java.time.Duration
import org.apache.kafka.clients.producer.KafkaProducer
import org.apache.kafka.clients.producer.Producer
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.common.KafkaException
import org.apache.kafka.common.errors.InterruptException

class KafkaLogAppender internal constructor(
    private val createProducer: (Map<String, Any>) -> Producer<ByteArray, ByteArray>
) : UnsynchronizedAppenderBase<ILoggingEvent>() {
    companion object {
        private const val REPORT_INTERVAL_MS = 60_000L
        private const val CLOSE_TIMEOUT_MS = 3_000L
    }

    private val lostLogReporter = LostLogReporter(intervalMs = REPORT_INTERVAL_MS)
    private var producer: Producer<ByteArray, ByteArray>? = null

    var servers: String = ""
    var topic: String = ""
    var username: String = ""
    var password: String = ""
    lateinit var encoder: Encoder<ILoggingEvent>

    constructor() : this(createProducer = { config -> KafkaProducer(config) })

    override fun start() {
        if (servers.isBlank()) {
            addInfo("로그 수집 서버 주소가 없어 전송하지 않습니다.")
            return
        }
        try {
            val config = KafkaLogProducerConfig.of(
                servers = servers,
                username = username,
                password = password
            )
            producer = createProducer(config)
            super.start()
        } catch (exception: KafkaException) {
            addWarn("로그 수집 서버에 연결할 수 없습니다.", exception)
        }
    }

    override fun append(event: ILoggingEvent) {
        val record = ProducerRecord<ByteArray, ByteArray>(topic, encoder.encode(event))
        try {
            producer?.send(record) { _, exception ->
                if (exception != null) {
                    reportLostLog(cause = exception)
                }
            }
        } catch (exception: InterruptException) {
            Thread.interrupted()
            reportLostLog(cause = exception)
        } catch (exception: KafkaException) {
            reportLostLog(cause = exception)
        }
    }

    override fun stop() {
        if (!isStarted) {
            return
        }
        super.stop()
        producer?.close(Duration.ofMillis(CLOSE_TIMEOUT_MS))
        encoder.stop()
    }

    private fun reportLostLog(cause: Exception) {
        lostLogReporter.report(
            cause = cause,
            now = System.currentTimeMillis()
        )
    }
}
