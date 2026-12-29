package com.thanksletter.modules.log

import org.apache.kafka.clients.CommonClientConfigs
import org.apache.kafka.clients.producer.ProducerConfig
import org.apache.kafka.common.config.SaslConfigs
import org.apache.kafka.common.serialization.ByteArraySerializer

internal object KafkaLogProducerConfig {
    private const val LOGIN_MODULE = "org.apache.kafka.common.security.scram.ScramLoginModule"
    private const val MAX_BLOCK_MS = 5_000
    private const val LINGER_MS = 100
    private const val BATCH_BYTES = 65_536
    private const val BUFFER_BYTES = 16_777_216L
    private const val REQUEST_TIMEOUT_MS = 10_000
    private const val DELIVERY_TIMEOUT_MS = 300_000
    private const val RECONNECT_BACKOFF_MS = 1_000L
    private const val RECONNECT_BACKOFF_MAX_MS = 30_000L

    fun of(
        servers: String,
        username: String,
        password: String
    ): Map<String, Any> {
        return mapOf(
            ProducerConfig.BOOTSTRAP_SERVERS_CONFIG to servers,
            ProducerConfig.CLIENT_ID_CONFIG to "thanksletter-log",
            ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG to ByteArraySerializer::class.java,
            ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG to ByteArraySerializer::class.java,
            ProducerConfig.ACKS_CONFIG to "all",
            ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG to true,
            ProducerConfig.COMPRESSION_TYPE_CONFIG to "lz4",
            ProducerConfig.LINGER_MS_CONFIG to LINGER_MS,
            ProducerConfig.BATCH_SIZE_CONFIG to BATCH_BYTES,
            ProducerConfig.BUFFER_MEMORY_CONFIG to BUFFER_BYTES,
            ProducerConfig.MAX_BLOCK_MS_CONFIG to MAX_BLOCK_MS,
            ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG to REQUEST_TIMEOUT_MS,
            ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG to DELIVERY_TIMEOUT_MS,
            ProducerConfig.RECONNECT_BACKOFF_MS_CONFIG to RECONNECT_BACKOFF_MS,
            ProducerConfig.RECONNECT_BACKOFF_MAX_MS_CONFIG to RECONNECT_BACKOFF_MAX_MS,
            CommonClientConfigs.SECURITY_PROTOCOL_CONFIG to "SASL_PLAINTEXT",
            SaslConfigs.SASL_MECHANISM to "SCRAM-SHA-512",
            SaslConfigs.SASL_JAAS_CONFIG to "$LOGIN_MODULE required username='$username' password='$password';"
        )
    }
}
