package com.thanksletter.modules.log

import ch.qos.logback.classic.AsyncAppender
import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.LoggerContext
import ch.qos.logback.classic.encoder.PatternLayoutEncoder
import ch.qos.logback.classic.util.LogbackMDCAdapter
import ch.qos.logback.core.status.Status
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.longs.shouldBeLessThan
import io.kotest.matchers.shouldBe
import java.net.ServerSocket
import kotlin.system.measureTimeMillis
import org.apache.kafka.clients.producer.MockProducer
import org.apache.kafka.clients.producer.Producer
import org.apache.kafka.common.KafkaException
import org.apache.kafka.common.errors.InterruptException
import org.apache.kafka.common.errors.TimeoutException
import org.apache.kafka.common.serialization.ByteArraySerializer

class KafkaLogAppenderUnitTest : DescribeSpec({
    lateinit var context: LoggerContext
    lateinit var logger: Logger
    lateinit var producer: MockProducer<ByteArray, ByteArray>

    fun appenderOf(
        servers: String,
        createProducer: (Map<String, Any>) -> Producer<ByteArray, ByteArray>
    ): KafkaLogAppender {
        val patternEncoder = PatternLayoutEncoder()
        patternEncoder.context = context
        patternEncoder.pattern = "%msg"
        patternEncoder.start()
        val appender = KafkaLogAppender(createProducer = createProducer)
        appender.context = context
        appender.servers = servers
        appender.topic = "log"
        appender.encoder = patternEncoder
        appender.start()
        return appender
    }

    beforeEach {
        context = LoggerContext()
        context.mdcAdapter = LogbackMDCAdapter()
        logger = context.getLogger("appender")
        logger.level = Level.INFO
        producer = MockProducer(true, null, ByteArraySerializer(), ByteArraySerializer())
    }

    afterEach {
        context.stop()
    }

    describe("로그 수집 서버 전송") {
        context("수집 서버가 정상이면") {
            it("로그를 지정한 토픽으로 전송한다.") {
                logger.addAppender(appenderOf(servers = "kafka:1", createProducer = { producer }))

                logger.info("첫 번째")
                logger.info("두 번째")

                producer.history().map { "${it.topic()}:${String(it.value())}" }
                    .shouldContainExactly("log:첫 번째", "log:두 번째")
            }
        }

        context("수집 서버 주소가 없으면") {
            it("전송을 시작하지 않는다.") {
                val appender = appenderOf(servers = "", createProducer = { producer })
                logger.addAppender(appender)

                logger.info("로그")

                appender.isStarted shouldBe false
                producer.history().shouldBeEmpty()
            }
        }

        context("전송 준비에 실패하면") {
            it("예외 없이 전송을 시작하지 않는다.") {
                val appender = appenderOf(
                    servers = "kafka:1",
                    createProducer = { throw KafkaException("연결 실패") }
                )

                appender.isStarted shouldBe false
            }

            it("앱 시작을 중단시키는 오류 상태를 기록하지 않는다.") {
                appenderOf(
                    servers = "kafka:1",
                    createProducer = { throw KafkaException("연결 실패") }
                )

                context.statusManager.copyOfStatusList.none { it.level == Status.ERROR } shouldBe true
            }
        }

        context("전송 중 종료 신호를 수신하면") {
            it("남은 로그를 계속 전송한다.") {
                producer.sendException = InterruptException("종료")
                logger.addAppender(appenderOf(servers = "kafka:1", createProducer = { producer }))

                logger.info("첫 번째")
                producer.sendException = null
                logger.info("두 번째")

                Thread.currentThread().isInterrupted shouldBe false
                producer.history().map { String(it.value()) }.shouldContainExactly("두 번째")
            }
        }

        context("전송 중 오류가 발생하면") {
            it("로그를 기록한 코드에 예외를 전달하지 않는다.") {
                producer.sendException = TimeoutException("시간 초과")
                logger.addAppender(appenderOf(servers = "kafka:1", createProducer = { producer }))

                logger.info("로그")

                producer.history().shouldBeEmpty()
            }
        }

        context("종료하면") {
            it("전송 연결을 닫는다.") {
                val appender = appenderOf(servers = "kafka:1", createProducer = { producer })

                appender.stop()

                producer.closed() shouldBe true
            }
        }

        context("수집 서버에 연결할 수 없으면") {
            it("대기열보다 많은 로그를 기록해도 기다리지 않는다.") {
                val closedPort = ServerSocket(0).use { it.localPort }
                val appender = KafkaLogAppender()
                appender.context = context
                appender.servers = "127.0.0.1:$closedPort"
                appender.topic = "log"
                appender.username = "username"
                appender.password = "password"
                val patternEncoder = PatternLayoutEncoder()
                patternEncoder.context = context
                patternEncoder.pattern = "%msg"
                patternEncoder.start()
                appender.encoder = patternEncoder
                appender.start()
                val asyncAppender = AsyncAppender()
                asyncAppender.context = context
                asyncAppender.queueSize = 256
                asyncAppender.isNeverBlock = true
                asyncAppender.addAppender(appender)
                asyncAppender.start()
                logger.addAppender(asyncAppender)

                val elapsedMs = measureTimeMillis {
                    repeat(10_000) { index -> logger.info("로그 {}", index) }
                }

                elapsedMs shouldBeLessThan 500
                asyncAppender.numberOfElementsInQueue shouldBeGreaterThan 0
            }
        }
    }
})
